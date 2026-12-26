package com.tomato.live.service;

import com.tomato.live.dto.Dtos.*;
import com.tomato.live.enums.Role;

public interface SupportService {
    Answer ask(long userId, Role role, Ask request);
}