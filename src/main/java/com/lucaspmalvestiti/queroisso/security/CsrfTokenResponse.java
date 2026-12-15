package com.lucaspmalvestiti.queroisso.security;

public record CsrfTokenResponse(String headerName, String token) {
}