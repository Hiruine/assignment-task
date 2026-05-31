package com.example.settlement.domain.port.in;

import com.example.settlement.domain.model.SettleBetCommand;
import com.example.settlement.domain.model.SettlementResult;

public interface SettleBetUseCase {
    SettlementResult settle(SettleBetCommand command);
}
