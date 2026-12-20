package com.simfinledger.app.data.remote

sealed class SimpleFinException(message: String, cause: Throwable? = null) : Exception(message, cause)

class InvalidTokenException(message: String, cause: Throwable? = null) :
    SimpleFinException(message, cause)

class AuthenticationFailedException(message: String) :
    SimpleFinException(message)

class PaymentRequiredException(message: String) :
    SimpleFinException(message)

class RateLimitedException(message: String) :
    SimpleFinException(message)

class NetworkException(message: String, cause: Throwable? = null) :
    SimpleFinException(message, cause)

class ParseException(message: String, cause: Throwable? = null) :
    SimpleFinException(message, cause)
