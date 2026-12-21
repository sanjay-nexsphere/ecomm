package com.smashpoint.complaint.entities;

import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.controller.*;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.service.*;

public enum ComplaintStatus {
    OPEN, ACKNOWLEDGED, IN_PROGRESS, ESCALATED, RESOLVED, CLOSED
}
