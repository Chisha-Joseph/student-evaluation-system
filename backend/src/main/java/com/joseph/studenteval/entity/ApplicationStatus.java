package com.joseph.studenteval.entity;

/**
 * Life cycle of a bonus application.
 *
 * <pre>
 * PENDING_REP --approve--> REP_APPROVED --approve--> ADVISOR_APPROVED  (points counted)
 *      |                       |
 *      |--reject-->  REP_REJECTED        |--reject--> ADVISOR_REJECTED (not counted)
 *      |--return-->  RETURNED --resubmit--> PENDING_REP
 * </pre>
 */
public enum ApplicationStatus {
    PENDING_REP,
    RETURNED,
    REP_APPROVED,
    REP_REJECTED,
    ADVISOR_APPROVED,
    ADVISOR_REJECTED
}
