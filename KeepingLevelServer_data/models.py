from sqlalchemy import Column, Integer, String, DateTime, Date, DECIMAL, func
from db import Base

class User(Base):
    __tablename__ = "users"
    id = Column(Integer, primary_key=True, autoincrement=True)
    openid = Column(String(64), unique=True, nullable=False)
    nickname = Column(String(50), default="")
    avatar = Column(String(255), default="")
    created_at = Column(DateTime, server_default=func.now())
    username = Column(String(30), unique=True, nullable=True)
    password_hash = Column(String(100), nullable=True)


class Account(Base):
    __tablename__ = "accounts"
    id = Column(Integer, primary_key=True, autoincrement=True)
    user_id = Column(Integer, nullable=False)
    name = Column(String(30), nullable=False)
    type = Column(String(20), nullable=False)
    initial_balance = Column(DECIMAL(12, 2), default=0)
    icon = Column(String(50), default="")
    created_at = Column(DateTime, server_default=func.now())


class Transaction(Base):
    __tablename__ = "transactions"
    id = Column(Integer, primary_key=True, autoincrement=True)
    user_id = Column(Integer, nullable=False)
    type = Column(Integer, nullable=False)          # 1支出 2收入 3转账
    amount = Column(DECIMAL(12, 2), nullable=False)
    account_id = Column(Integer, nullable=False)
    to_account_id = Column(Integer, nullable=True)
    category = Column(String(20), nullable=False)
    remark = Column(String(100), default="")
    trans_date = Column(Date, nullable=False)
    created_at = Column(DateTime, server_default=func.now())