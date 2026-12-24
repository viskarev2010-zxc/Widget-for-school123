package com.example.widget.sync

class SessionExpiredException : Exception("Сессия дневника истекла, требуется повторный вход")

class HttpException(val code: Int) : Exception("HTTP $code")
