package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.AppSetting;
import com.finvest.backend.domain.User;
import com.finvest.backend.repository.AppSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SettingsService {
    public static final String RISK_FREE = "risk_free_rate_annual_pct";
    public static final String VAR_CONFIDENCE = "var_confidence";
    public static final String VAR_HORIZON = "var_horizon_periods";
    public static final String MIN_OBS_VAR = "min_observations_var";
    public static final String MIN_OBS_VOL = "min_observations_volatility";
    public static final String BENCHMARK = "default_benchmark_id";
    public static final String TRADING = "trading_enabled";

    private final AppSettingRepository repo;
    private final AuditService audit;

    public SettingsService(AppSettingRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    public List<AppSetting> all() {
        return repo.findAll().stream().sorted((a, b) -> a.getKey().compareTo(b.getKey())).toList();
    }

    public Optional<String> get(String key) {
        return repo.findById(key).map(AppSetting::getValue).filter(v -> !v.isBlank());
    }

    public Optional<Double> getDouble(String key) {
        return get(key).flatMap(v -> {
            try {
                return Optional.of(Double.parseDouble(v.trim()));
            } catch (NumberFormatException e) {
                return Optional.empty();
            }
        });
    }

    public double getDouble(String key, double fallback) {
        return getDouble(key).orElse(fallback);
    }

    public int getInt(String key, int fallback) {
        return getDouble(key).map(Double::intValue).orElse(fallback);
    }

    public boolean tradingEnabled() {
        return get(TRADING).map(v -> v.equalsIgnoreCase("true")).orElse(true);
    }

    @Transactional
    public AppSetting update(User actor, String key, String value) {
        AppSetting s = repo.findById(key).orElseThrow(() -> ApiException.notFound("Setting " + key));
        String v = value == null ? null : value.trim();
        validate(key, v);
        String old = s.getValue();
        s.setValue(v == null || v.isEmpty() ? null : v);
        s.setUpdatedBy(actor.getId());
        s.setUpdatedAt(LocalDateTime.now());
        audit.log(actor, "SETTING_UPDATED", "app_setting", key, old + " -> " + s.getValue());
        return s;
    }

    private void validate(String key, String v) {
        if (v == null || v.isEmpty()) return;
        try {
            switch (key) {
                case RISK_FREE -> range(Double.parseDouble(v), 0, 30, "Risk-free rate must be between 0 and 30 (%)");
                case VAR_CONFIDENCE -> range(Double.parseDouble(v), 0.80, 0.995, "VaR confidence must be between 0.80 and 0.995");
                case VAR_HORIZON -> range(Integer.parseInt(v), 1, 260, "VaR horizon must be 1-260 periods");
                case MIN_OBS_VAR, MIN_OBS_VOL -> range(Integer.parseInt(v), 2, 5000, "Minimum observations must be 2-5000");
                case BENCHMARK -> Integer.parseInt(v);
                case TRADING -> {
                    if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false"))
                        throw ApiException.badRequest("trading_enabled must be true or false");
                }
                default -> { }
            }
        } catch (NumberFormatException e) {
            throw ApiException.badRequest("Invalid number for " + key);
        }
    }

    private static void range(double v, double lo, double hi, String msg) {
        if (v < lo || v > hi) throw ApiException.badRequest(msg);
    }
}
