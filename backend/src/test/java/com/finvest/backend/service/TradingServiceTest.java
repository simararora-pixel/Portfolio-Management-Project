package com.finvest.backend.service;

import com.finvest.backend.common.ApiException;
import com.finvest.backend.domain.*;
import com.finvest.backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TradingServiceTest {
    @Mock PortfolioRepository portfolios;
    @Mock AssetRepository assets;
    @Mock HoldingRepository holdings;
    @Mock TradeRepository trades;
    @Mock CashMovementRepository cash;
    @Mock ValuationService valuation;
    @Mock AuditService audit;
    @Mock SettingsService settings;

    TradingService service;
    Portfolio portfolio;
    Asset reliance;
    User manager;

    @BeforeEach
    void setUp() {
        service = new TradingService(portfolios, assets, holdings, trades, cash, valuation, audit, settings);
        portfolio = new Portfolio();
        ReflectionTestUtils.setField(portfolio, "id", 1);
        portfolio.setAvailableCash(new BigDecimal("125000.00"));
        reliance = new Asset();
        ReflectionTestUtils.setField(reliance, "id", 1);
        reliance.setTicker("RELIANCE");
        reliance.setCurrentPrice(new BigDecimal("2650.00"));
        manager = new User();
        ReflectionTestUtils.setField(manager, "id", 2);
        manager.setRole(Role.MANAGER);
        lenient().when(settings.tradingEnabled()).thenReturn(true);
        lenient().when(portfolios.lockById(1)).thenReturn(Optional.of(portfolio));
        lenient().when(assets.findById(1)).thenReturn(Optional.of(reliance));
    }

    private Holding existingHolding(int qty, String avg) {
        Holding h = new Holding();
        h.setPortfolio(portfolio);
        h.setAsset(reliance);
        h.setQuantity(qty);
        h.setAveragePrice(new BigDecimal(avg));
        return h;
    }

    @Test
    void buyUsesServerPriceAndUpdatesWeightedAverage() {
        Holding h = existingHolding(20, "2445.00");
        when(holdings.findOne(1, 1)).thenReturn(Optional.of(h));

        Trade t = service.execute(manager, 1, "BUY", 1, 10, null);

        assertEquals(new BigDecimal("2650.00"), t.getPrice());
        assertEquals(30, h.getQuantity());
        // (20 x 2445 + 10 x 2650) / 30 = 2513.33
        assertEquals(new BigDecimal("2513.33"), h.getAveragePrice());
        // 125000 - 26500
        assertEquals(0, new BigDecimal("98500.00").compareTo(portfolio.getAvailableCash()));
        verify(valuation).refreshCaches(portfolio);
        verify(audit).log(eq(manager), eq("TRADE_BUY"), eq("portfolio"), eq(1), any());
    }

    @Test
    void buyRejectedWhenCashIsInsufficient() {
        ApiException ex = assertThrows(ApiException.class, () -> service.execute(manager, 1, "BUY", 1, 100, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        assertTrue(ex.getMessage().contains("Insufficient cash"));
        verify(trades, never()).save(any());
        assertEquals(0, new BigDecimal("125000.00").compareTo(portfolio.getAvailableCash()));
    }

    @Test
    void sellRecordsRealizedPnlAtAverageCost() {
        Holding h = existingHolding(20, "2445.00");
        when(holdings.findOne(1, 1)).thenReturn(Optional.of(h));

        Trade t = service.execute(manager, 1, "SELL", 1, 5, null);

        assertEquals(15, h.getQuantity());
        // (2650 - 2445) x 5 = 1025
        assertEquals(new BigDecimal("1025.00"), t.getRealizedPnl());
        assertEquals(0, new BigDecimal("138250.00").compareTo(portfolio.getAvailableCash()));
    }

    @Test
    void sellingEverythingRemovesTheHolding() {
        Holding h = existingHolding(20, "2445.00");
        when(holdings.findOne(1, 1)).thenReturn(Optional.of(h));
        service.execute(manager, 1, "SELL", 1, 20, null);
        verify(holdings).delete(h);
    }

    @Test
    void cannotSellMoreThanHeld() {
        when(holdings.findOne(1, 1)).thenReturn(Optional.of(existingHolding(20, "2445.00")));
        ApiException ex = assertThrows(ApiException.class, () -> service.execute(manager, 1, "SELL", 1, 21, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void tradingSwitchBlocksTrades() {
        when(settings.tradingEnabled()).thenReturn(false);
        assertThrows(ApiException.class, () -> service.execute(manager, 1, "BUY", 1, 1, null));
        verify(portfolios, never()).lockById(any());
    }

    @Test
    void withdrawCannotOverdraw() {
        assertThrows(ApiException.class, () -> service.moveCash(manager, 1, "WITHDRAW", new BigDecimal("125000.01"), null));
        CashMovement m = service.moveCash(manager, 1, "WITHDRAW", new BigDecimal("25000"), null);
        assertEquals(0, new BigDecimal("100000.00").compareTo(portfolio.getAvailableCash()));
        ArgumentCaptor<CashMovement> saved = ArgumentCaptor.forClass(CashMovement.class);
        verify(cash).save(saved.capture());
        assertEquals("WITHDRAW", saved.getValue().getType());
        assertSame(m, saved.getValue());
    }
}
