package com.smashpoint.order.beans;

import java.time.Instant;
import java.time.Month;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public enum Outcome {
            CONFIRMED, ALREADY_CONFIRMED, RESERVATION_LOST
        }
