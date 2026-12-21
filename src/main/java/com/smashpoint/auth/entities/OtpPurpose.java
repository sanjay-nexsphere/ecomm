package com.smashpoint.auth.entities;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.service.*;

public enum OtpPurpose {
    LOGIN,
    SIGNUP,
    GUEST_CHECKOUT,
    ADMIN_2FA
}
