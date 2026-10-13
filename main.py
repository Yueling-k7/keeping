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
    return {"code": 0, "data": [account_to_dict(a) for a in accounts]}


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