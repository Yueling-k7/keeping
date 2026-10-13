from sqlalchemy import Column, Integer, String, DateTime, func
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