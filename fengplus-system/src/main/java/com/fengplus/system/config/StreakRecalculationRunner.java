package com.fengplus.system.config;

import com.fengplus.system.service.UserService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StreakRecalculationRunner implements ApplicationRunner {

    private final UserService userService;

    public StreakRecalculationRunner(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void run(ApplicationArguments args) {
        userService.recalculateAllStreaks();
    }
}
