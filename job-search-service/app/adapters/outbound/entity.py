"""Read model owned by the publisher; this service never creates its schema."""

from sqlalchemy import Boolean, String, Text
from sqlalchemy.dialects.postgresql import ARRAY
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column


class Base(DeclarativeBase):
    pass


class JobSearchDocument(Base):
    __tablename__ = "job_search_documents"

    id: Mapped[str] = mapped_column(String(128), primary_key=True)
    title: Mapped[str] = mapped_column(String(300))
    company: Mapped[str] = mapped_column(String(200))
    location: Mapped[str] = mapped_column(String(200))
    salary: Mapped[str] = mapped_column(String(200))
    mode: Mapped[str] = mapped_column(String(32))
    level: Mapped[str] = mapped_column(String(80))
    skills: Mapped[list[str]] = mapped_column(ARRAY(Text))
    description: Mapped[str] = mapped_column(Text)
    demo: Mapped[bool] = mapped_column(Boolean)
    keywords: Mapped[list[str]] = mapped_column(ARRAY(Text))
    published: Mapped[bool] = mapped_column(Boolean)
