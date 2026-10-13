from fastapi import FastAPI, Depends, HTTPException
from sqlalchemy.orm import Session
from pydantic import BaseModel, Field

from db import get_db
from models import User
from auth import (
    hash_password,
    verify_password,
    create_token,
    current_user,
)

app = FastAPI(title="KeepingLevel API")


# ---------- 请求体模型 ----------
class RegisterBody(BaseModel):
    username: str = Field(..., min_length=3, max_length=30)
    password: str = Field(..., min_length=6, max_length=50)
    nickname: str = ""


class LoginBody(BaseModel):
    username: str
    password: str


# ---------- 响应模型 ----------
def user_to_dict(user: User) -> dict:
    return {
        "id": user.id,
        "username": user.username,
        "nickname": user.nickname,
        "avatar": user.avatar,
    }


# ---------- 健康检查 ----------
@app.get("/api/ping")
def ping():
    return {"code": 0, "msg": "pong"}


@app.get("/api/test-db")
def test_db(db: Session = Depends(get_db)):
    count = db.query(User).count()
    users = db.query(User).all()
    return {
        "code": 0,
        "count": count,
        "users": [
            {"id": u.id, "openid": u.openid, "nickname": u.nickname}
            for u in users
        ],
    }


# ---------- 注册 ----------
@app.post("/api/register")
def register(body: RegisterBody, db: Session = Depends(get_db)):
    # 用户名已存在？
    if db.query(User).filter_by(username=body.username).first():
        raise HTTPException(400, "用户名已存在")

    # 创建用户
    user = User(
        username=body.username,
        password_hash=hash_password(body.password),
        nickname=body.nickname or body.username,
        openid=f"local_{body.username}",  # 兼容原 openid 唯一约束
    )
    db.add(user)
    db.commit()
    db.refresh(user)

    token = create_token(user.id)
    return {"code": 0, "token": token, "user": user_to_dict(user)}


# ---------- 登录 ----------
@app.post("/api/login")
def login(body: LoginBody, db: Session = Depends(get_db)):
    user = db.query(User).filter_by(username=body.username).first()
    if not user or not user.password_hash:
        raise HTTPException(400, "用户名或密码错误")
    if not verify_password(body.password, user.password_hash):
        raise HTTPException(400, "用户名或密码错误")

    token = create_token(user.id)
    return {"code": 0, "token": token, "user": user_to_dict(user)}


# ---------- 获取当前用户 ----------
@app.get("/api/me")
def me(user: User = Depends(current_user)):
    return {"code": 0, "user": user_to_dict(user)}

# ---------- 账户相关 ----------
from pydantic import BaseModel as PydanticBaseModel
from typing import Optional
from models import Account


class AccountCreate(PydanticBaseModel):
    name: str
    type: str
    initial_balance: float = 0
    icon: str = ""


def account_to_dict(a: Account) -> dict:
    return {
        "id": a.id,
        "name": a.name,
        "type": a.type,
        "initial_balance": float(a.initial_balance),
        "icon": a.icon,
    }


@app.post("/api/accounts")
def create_account(
    body: AccountCreate,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    acc = Account(
        user_id=user.id,
        name=body.name,
        type=body.type,
        initial_balance=body.initial_balance,
        icon=body.icon,
    )
    db.add(acc)
    db.commit()
    db.refresh(acc)
    return {"code": 0, "data": account_to_dict(acc)}


@app.get("/api/accounts")
def list_accounts(
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    accounts = (
        db.query(Account)
        .filter(Account.user_id == user.id)
        .order_by(Account.id.desc())
        .all()
    )
    result = []
    for a in accounts:
        # 收入（type=2，进这个账户）
        income = db.query(sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)).filter(
            Transaction.user_id == user.id,
            Transaction.type == 2,
            Transaction.account_id == a.id,
        ).scalar()

        # 支出（type=1，出这个账户）
        expense = db.query(sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)).filter(
            Transaction.user_id == user.id,
            Transaction.type == 1,
            Transaction.account_id == a.id,
        ).scalar()

        # 转入（type=3，转到这个账户）
        transfer_in = db.query(sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)).filter(
            Transaction.user_id == user.id,
            Transaction.type == 3,
            Transaction.to_account_id == a.id,
        ).scalar()

        # 转出（type=3，从这个账户转出）
        transfer_out = db.query(sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)).filter(
            Transaction.user_id == user.id,
            Transaction.type == 3,
            Transaction.account_id == a.id,
        ).scalar()

        balance = (
            float(a.initial_balance)
            + float(income)
            - float(expense)
            + float(transfer_in)
            - float(transfer_out)
        )

        d = account_to_dict(a)
        d["initial_balance"] = round(balance, 2)   # 直接覆盖成"当前余额"
        result.append(d)

    return {"code": 0, "data": result}


@app.delete("/api/accounts/{account_id}")
def delete_account(
    account_id: int,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    acc = (
        db.query(Account)
        .filter(Account.id == account_id, Account.user_id == user.id)
        .first()
    )
    if not acc:
        raise HTTPException(404, "账户不存在")
    db.delete(acc)
    db.commit()
    return {"code": 0, "msg": "已删除"}

# ---------- 交易相关 ----------
from datetime import date
from sqlalchemy import func as sqlfunc
from models import Transaction


class TransactionCreate(PydanticBaseModel):
    type: int                       # 1支出 2收入 3转账
    amount: float
    account_id: int
    to_account_id: Optional[int] = None
    category: str
    remark: str = ""
    trans_date: date


def transaction_to_dict(t: Transaction) -> dict:
    return {
        "id": t.id,
        "type": t.type,
        "amount": float(t.amount),
        "account_id": t.account_id,
        "to_account_id": t.to_account_id,
        "category": t.category,
        "remark": t.remark,
        "trans_date": t.trans_date.isoformat(),
    }


@app.post("/api/transactions")
def create_transaction(
    body: TransactionCreate,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    if body.type not in (1, 2, 3):
        raise HTTPException(400, "type 必须是 1、2、3")
    if body.amount <= 0:
        raise HTTPException(400, "金额必须大于 0")
    if body.type == 3 and not body.to_account_id:
        raise HTTPException(400, "转账必须指定目标账户")

    # 验证账户属于当前用户
    acc = db.query(Account).filter(
        Account.id == body.account_id, Account.user_id == user.id
    ).first()
    if not acc:
        raise HTTPException(404, "账户不存在")

    if body.type == 3:
        to_acc = db.query(Account).filter(
            Account.id == body.to_account_id, Account.user_id == user.id
        ).first()
        if not to_acc:
            raise HTTPException(404, "目标账户不存在")
        if to_acc.id == acc.id:
            raise HTTPException(400, "转出和转入不能是同一账户")

    t = Transaction(
        user_id=user.id,
        type=body.type,
        amount=body.amount,
        account_id=body.account_id,
        to_account_id=body.to_account_id,
        category=body.category,
        remark=body.remark,
        trans_date=body.trans_date,
    )
    db.add(t)
    db.commit()
    db.refresh(t)
    return {"code": 0, "data": transaction_to_dict(t)}


@app.get("/api/transactions")
def list_transactions(
    account_id: Optional[int] = None,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    q = db.query(Transaction).filter(Transaction.user_id == user.id)
    if account_id:
        q = q.filter(
            (Transaction.account_id == account_id)
            | (Transaction.to_account_id == account_id)
        )
    rows = q.order_by(Transaction.trans_date.desc(), Transaction.id.desc()).all()
    return {"code": 0, "data": [transaction_to_dict(t) for t in rows]}


@app.delete("/api/transactions/{trans_id}")
def delete_transaction(
    trans_id: int,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    t = db.query(Transaction).filter(
        Transaction.id == trans_id, Transaction.user_id == user.id
    ).first()
    if not t:
        raise HTTPException(404, "交易不存在")
    db.delete(t)
    db.commit()
    return {"code": 0, "msg": "已删除"}

# ---------- 统计相关 ----------
from datetime import date as date_type
from calendar import monthrange


def get_month_range(month_str: str):
    """month_str 格式 2026-10，返回该月第一天和最后一天"""
    year, m = map(int, month_str.split("-"))
    first_day = date_type(year, m, 1)
    last_day = date_type(year, m, monthrange(year, m)[1])
    return first_day, last_day


@app.get("/api/stats/summary")
def stats_summary(
    month: str,  # 格式 2026-10
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    first_day, last_day = get_month_range(month)

    base = db.query(Transaction).filter(
        Transaction.user_id == user.id,
        Transaction.trans_date >= first_day,
        Transaction.trans_date <= last_day,
    )

    income = base.filter(Transaction.type == 2).with_entities(
        sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)
    ).scalar()

    expense = base.filter(Transaction.type == 1).with_entities(
        sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)
    ).scalar()

    return {
        "code": 0,
        "data": {
            "month": month,
            "income": round(float(income), 2),
            "expense": round(float(expense), 2),
            "balance": round(float(income) - float(expense), 2),
        },
    }


@app.get("/api/stats/by-category")
def stats_by_category(
    month: str,
    type: int = 1,  # 1支出 2收入
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    first_day, last_day = get_month_range(month)

    rows = (
        db.query(
            Transaction.category,
            sqlfunc.sum(Transaction.amount).label("total"),
        )
        .filter(
            Transaction.user_id == user.id,
            Transaction.type == type,
            Transaction.trans_date >= first_day,
            Transaction.trans_date <= last_day,
        )
        .group_by(Transaction.category)
        .order_by(sqlfunc.sum(Transaction.amount).desc())
        .all()
    )

    return {
        "code": 0,
        "data": [
            {"category": r.category, "amount": round(float(r.total), 2)}
            for r in rows
        ],
    }


@app.get("/api/stats/trend")
def stats_trend(
    months: int = 6,
    user: User = Depends(current_user),
    db: Session = Depends(get_db),
):
    """最近 N 个月的收支"""
    today = date_type.today()
    result = []

    for i in range(months - 1, -1, -1):
        # 从当前月往前推
        year = today.year
        m = today.month - i
        while m <= 0:
            m += 12
            year -= 1
        month_str = f"{year:04d}-{m:02d}"

        first_day, last_day = get_month_range(month_str)

        base = db.query(Transaction).filter(
            Transaction.user_id == user.id,
            Transaction.trans_date >= first_day,
            Transaction.trans_date <= last_day,
        )

        income = base.filter(Transaction.type == 2).with_entities(
            sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)
        ).scalar()

        expense = base.filter(Transaction.type == 1).with_entities(
            sqlfunc.coalesce(sqlfunc.sum(Transaction.amount), 0)
        ).scalar()

        result.append({
            "month": month_str,
            "income": round(float(income), 2),
            "expense": round(float(expense), 2),
        })

    return {"code": 0, "data": result}