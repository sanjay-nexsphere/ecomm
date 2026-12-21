package com.smashpoint.marketing.entities;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

public enum DiscountType { PERCENT, FLAT, FREE_SHIPPING }
