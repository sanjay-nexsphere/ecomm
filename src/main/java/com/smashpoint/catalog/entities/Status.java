package com.smashpoint.catalog.entities;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public enum Status { SCHEDULED, APPLIED, ENDED, CANCELLED }
