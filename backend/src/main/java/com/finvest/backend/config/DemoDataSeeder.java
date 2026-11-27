package com.finvest.backend.config;

import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import com.finvest.backend.service.TradingService;
import com.finvest.backend.service.UserService;
import com.finvest.backend.web.dto.Dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * OPTIONAL demo accounts, only with the "demo" Spring profile (SPRING_PROFILES_ACTIVE=demo).
 * Adds one manager and two clients (all @finvest.demo emails so they are obviously not real),
 * funds two portfolios and buys assets at the CURRENT prices through the normal trading service.
 * It does not invent price history or past performance. Runs once: skipped if the demo
 * manager already exists. Existing data is never modified.
 */
@Component
@Profile("demo")
@Order(2)
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository users;
    private final AssetRepository assets;
    private final PortfolioRepository portfolios;
    private final UserService userService;
    private final TradingService trading;
    private final String password;

    public DemoDataSeeder(UserRepository users, AssetRepository assets, PortfolioRepository portfolios,
                          UserService userService, TradingService trading,
                          @Value("${finvest.bootstrap-password}") String bootstrapPassword) {
        this.users = users;
        this.assets = assets;
        this.portfolios = portfolios;
        this.userService = userService;
        this.trading = trading;
        this.password = bootstrapPassword == null || bootstrapPassword.length() < 8 ? "Demo@12345" : bootstrapPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByEmailIgnoreCase("manager@finvest.demo")) return;
        User admin = users.findByRole(Role.ADMIN).stream().findFirst().orElse(null);
        if (admin == null) {
            log.warn("Demo seeding skipped: no administrator exists");
            return;
        }
        UserView mgr = userService.create(admin, new CreateUserRequest("Demo Manager", "manager@finvest.demo",
                Role.MANAGER, password, null, null));
        UserView c1 = userService.create(admin, new CreateUserRequest("Demo Client One", "client1@finvest.demo",
                Role.CLIENT, password, null, mgr.id()));
        UserView c2 = userService.create(admin, new CreateUserRequest("Demo Client Two", "client2@finvest.demo",
                Role.CLIENT, password, null, mgr.id()));
        userService.saveProfile(admin, c1.id(), new ClientProfileRequest("Aggressive", "Long-term wealth creation", 10, null, null));
        userService.saveProfile(admin, c2.id(), new ClientProfileRequest("Conservative", "Capital preservation", 3, "No single stock above 20%", null));

        Integer p1 = newPortfolio(c1.id(), "Growth Portfolio (demo)", new BigDecimal("500000"), admin);
        Integer p2 = newPortfolio(c2.id(), "Stable Income (demo)", new BigDecimal("300000"), admin);
        User manager = users.findById(mgr.id()).orElseThrow();
        buy(manager, p1, "RELIANCE", 40);
        buy(manager, p1, "TCS", 30);
        buy(manager, p1, "INFY", 50);
        buy(manager, p2, "HDFCBANK", 40);
        buy(manager, p2, "INFY", 30);
        log.info("Demo data created: manager@finvest.demo, client1@finvest.demo, client2@finvest.demo (password: the bootstrap password, or Demo@12345)");
    }

    private Integer newPortfolio(Integer ownerId, String name, BigDecimal cash, User admin) {
        Portfolio p = new Portfolio();
        p.setOwner(users.findById(ownerId).orElseThrow());
        p.setName(name);
        p.setAvailableCash(BigDecimal.ZERO);
        p.setTotalValue(BigDecimal.ZERO);
        portfolios.save(p);
        trading.moveCash(admin, p.getId(), "DEPOSIT", cash, "Demo funding");
        return p.getId();
    }

    private void buy(User manager, Integer portfolioId, String ticker, int qty) {
        assets.findByTickerIgnoreCase(ticker).ifPresent(a ->
                trading.execute(manager, portfolioId, "BUY", a.getId(), qty, "Demo seed"));
    }
}
