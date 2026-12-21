package com.agro.projectmonitoring.service;
import com.agro.projectmonitoring.entity.User;

public interface JwtTokenService {

    String generateAccessToken(User user);

    long getAccessTokenExpiresInSeconds();
}