package com.smashpoint.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MailProperties {
    private boolean enabled = true;
    private String host = "";
    private int port = 587;
    private String username = "";
    private String password = "";
    private String from = "no-reply@smashpoint.in";
    private String fromName = "SmashPoint";
    private boolean starttls = true;
    private boolean ssl = false;
    private long timeoutMs = 10000;
}
