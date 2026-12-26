package com.tomato.live.service;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.entity.AppUser;

public interface AuthService {
    Token register(Register request);
    Token login(Login request);
    String issue(AppUser user);
}