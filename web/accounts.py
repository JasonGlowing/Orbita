"""Проверка полей и работа с локальными учётными записями."""
from contextlib import closing
from hashlib import pbkdf2_hmac
from hmac import compare_digest
from pathlib import Path
import re
import secrets
import sqlite3

ITERATIONS = 600_000


def valid_email(value: str) -> bool:
    local, _, domain = value.partition("@")
    labels = domain.split(".")
    return bool(
        len(value) <= 254 and 1 <= len(local) <= 64
        and all(re.fullmatch(r"[a-zA-Z0-9_+%-]+", part) for part in local.split("."))
        and len(labels) >= 2 and re.fullmatch(r"[a-zA-Z]{2,63}", labels[-1])
        and all(re.fullmatch(r"[a-zA-Z0-9-]{1,63}", label)
                and not label.startswith("-") and not label.endswith("-") for label in labels)
    )


def strength(password: str) -> int:
    if not password:
        return 0
    if len(password) < 8 or len(set(password)) < 4:
        return 1
    criteria = [
        any(c.isupper() for c in password), any(c.islower() for c in password),
        any(c.isdigit() for c in password), any(not c.isalnum() for c in password),
        len(password) >= 12,
    ]
    return min(4, max(1, sum(criteria)))


def validate(data: dict, register: bool) -> dict:
    errors = {}
    fields = ("name", "login", "email", "phone", "password", "repeat") if register else ("login", "password")
    for key in fields:
        value = data.get(key, "")
        if not value.strip():
            errors[key] = "Заполните поле"
        elif not register:
            continue
        elif key == "name" and not all(s.isalpha() for s in re.split("[ ’'-]", value)):
            errors[key] = "Введите имя буквами"
        elif key == "login" and not re.fullmatch(r"[a-zA-Z0-9_]{3,24}", value):
            errors[key] = "3–24 знака, латиница, цифры или _"
        elif key == "email" and not valid_email(value):
            errors[key] = "Пример — anna@example.org"
        elif key == "phone" and not re.fullmatch(
            r"(?:\+7|7|8)(?:\([0-9]{3}\)|[0-9]{3})[0-9]{7}", re.sub("[ -]", "", value)
        ):
            errors[key] = "Введите 11 цифр с +7, 7 или 8"
        elif key == "password" and len(value) < 8:
            errors[key] = "Минимум 8 символов"
        elif key == "repeat" and value != data["password"]:
            errors[key] = "Пароли не совпадают"
    return errors


def digest(password: str, salt: bytes) -> bytes:
    return pbkdf2_hmac("sha256", password.encode("utf-8"), salt, ITERATIONS, dklen=32)


def authenticate(path: Path, data: dict, register: bool) -> tuple[dict, dict]:
    """Возвращает только публичные поля профиля и ошибки. Соединение живёт один запрос."""
    errors = validate(data, register)
    if errors:
        return {}, errors
    path.parent.mkdir(parents=True, exist_ok=True, mode=0o700)
    path.touch(exist_ok=True, mode=0o600)
    with closing(sqlite3.connect(path)) as db, db:
        db.row_factory = sqlite3.Row
        db.execute("""CREATE TABLE IF NOT EXISTS users (
            login TEXT PRIMARY KEY COLLATE NOCASE NOT NULL,
            email TEXT UNIQUE COLLATE NOCASE NOT NULL,
            name TEXT NOT NULL, phone TEXT NOT NULL,
            salt BLOB NOT NULL, digest BLOB NOT NULL
        )""")
        if register:
            salt = secrets.token_bytes(16)
            try:
                db.execute("INSERT INTO users (login,email,name,phone,salt,digest) VALUES (?,?,?,?,?,?)",
                           (data["login"], data["email"], data["name"], data["phone"],
                            salt, digest(data["password"], salt)))
            except sqlite3.IntegrityError:
                if db.execute("SELECT 1 FROM users WHERE login=?", (data["login"],)).fetchone():
                    errors["login"] = "Логин уже занят"
                if db.execute("SELECT 1 FROM users WHERE email=?", (data["email"],)).fetchone():
                    errors["email"] = "Почта уже используется"
                if not errors:
                    raise
                return {}, errors
            row = data
        else:
            row = db.execute("SELECT * FROM users WHERE login=? OR email=?",
                             (data["login"], data["login"])).fetchone()
            if not row or not compare_digest(digest(data["password"], row["salt"]), row["digest"]):
                return {}, {"notice": "Проверьте логин или почту и пароль"}
        return {key: row[key] for key in ("name", "login", "email", "phone")}, {}
