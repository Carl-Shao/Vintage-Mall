package cn.vintage.user.config;

import cn.vintage.user.dao.UserDao;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupRunner implements ApplicationRunner {
    private final UserDao userDao;
    private final String initialPassword;

    public StartupRunner(UserDao userDao, @Value("${vintage.admin.initial-password:}") String initialPassword) {
        this.userDao = userDao;
        this.initialPassword = initialPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        userDao.initializeSeedAdmin(initialPassword);
    }
}
