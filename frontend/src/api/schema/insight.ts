// Generated from /v3/api-docs/insight by scripts/generate-api.mjs. Do not edit by hand.
export interface paths {
    "/api/v1/risk/recalculate": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Recalculate the current week now (the scheduled run is Monday 06:00) */
        post: operations["recalculate"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/students/{id}/stats": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Student statistics in every group (teachers: own groups, no amounts) */
        get: operations["student"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/students/{id}/risk": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Weekly risk history of a student with reasons */
        get: operations["history"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/risk/students": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Students by latest weekly risk, highest score first (filters: level, groupId) */
        get: operations["students"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/reports/attendance": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Attendance report (BR-07) for a period; teachers must pass one of their groups */
        get: operations["attendance"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{id}/stats": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Group statistics: attendance, grades, payment badges, risk per student */
        get: operations["group"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/dashboard/teacher": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Own groups with students, payment badges and risk */
        get: operations["teacher"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/dashboard/student": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Own attendance, grades, videos and payments */
        get: operations["student_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/dashboard/parent/{studentId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Dashboard of a linked child, with risk level */
        get: operations["parent"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/dashboard/admin": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Center dashboard */
        get: operations["admin"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        ApiResponseRiskRunResult: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["RiskRunResult"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        FieldErrorDetail: {
            field?: string;
            message?: string;
        };
        RiskRunResult: {
            /** Format: date */
            week?: string;
            /** Format: int32 */
            calculated?: number;
            /** Format: int32 */
            changed?: number;
        };
        ApiResponseStudentStats: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["StudentStats"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        StudentGroupStats: {
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            courseName?: string;
            attendancePercent?: number;
            /** Format: int32 */
            lessons?: number;
            /** Format: int32 */
            present?: number;
            /** Format: int32 */
            late?: number;
            /** Format: int32 */
            absent?: number;
            /** Format: int32 */
            consecutiveAbsent?: number;
            averageGrade?: number;
            /** Format: int32 */
            gradeCount?: number;
            lastGrades?: number[];
            gradeTrend?: number;
            /** Format: int32 */
            videosCompleted?: number;
            /** Format: date-time */
            lastWatchedAt?: string;
            paymentStatus?: string;
            debt?: number;
            /** Format: int32 */
            overdueDays?: number;
            /** @enum {string} */
            riskLevel?: "GREEN" | "YELLOW" | "RED";
            /** Format: int32 */
            riskScore?: number;
        };
        StudentStats: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            period?: string;
            groups?: components["schemas"]["StudentGroupStats"][];
            totalDebt?: number;
        };
        ApiResponseListRiskRow: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["RiskRow"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        RiskReason: {
            code?: string;
            /** Format: int32 */
            points?: number;
            detail?: string;
        };
        RiskRow: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            /** Format: date */
            week?: string;
            /** Format: int32 */
            score?: number;
            /** @enum {string} */
            level?: "GREEN" | "YELLOW" | "RED";
            reasons?: components["schemas"]["RiskReason"][];
            /** Format: date-time */
            calculatedAt?: string;
        };
        ApiResponseAttendanceReport: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["AttendanceReport"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        AttendanceReport: {
            /** Format: uuid */
            groupId?: string;
            /** Format: date */
            from?: string;
            /** Format: date */
            to?: string;
            averagePercent?: number;
            rows?: components["schemas"]["AttendanceReportRow"][];
        };
        AttendanceReportRow: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            /** Format: int32 */
            total?: number;
            /** Format: int32 */
            present?: number;
            /** Format: int32 */
            late?: number;
            /** Format: int32 */
            absent?: number;
            percent?: number;
        };
        ApiResponseGroupStats: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GroupStats"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GroupStats: {
            /** Format: uuid */
            groupId?: string;
            name?: string;
            courseName?: string;
            /** Format: uuid */
            teacherId?: string;
            period?: string;
            /** Format: int32 */
            students?: number;
            attendancePercent?: number;
            averageGrade?: number;
            paymentStatusCounts?: {
                [key: string]: number;
            };
            riskCounts?: {
                [key: string]: number;
            };
            rows?: components["schemas"]["GroupStudentRow"][];
        };
        GroupStudentRow: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            attendancePercent?: number;
            /** Format: int32 */
            consecutiveAbsent?: number;
            averageGrade?: number;
            gradeTrend?: number;
            /** Format: int32 */
            videosCompleted?: number;
            paymentStatus?: string;
            debt?: number;
            /** @enum {string} */
            riskLevel?: "GREEN" | "YELLOW" | "RED";
            /** Format: int32 */
            riskScore?: number;
        };
        ApiResponseTeacherDashboard: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["TeacherDashboard"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        TeacherDashboard: {
            /** Format: uuid */
            teacherId?: string;
            groups?: components["schemas"]["GroupStats"][];
            atRisk?: components["schemas"]["RiskRow"][];
        };
        AdminDashboard: {
            period?: string;
            /** Format: int32 */
            activeStudents?: number;
            /** Format: int32 */
            activeGroups?: number;
            averageAttendance?: number;
            averageGrade?: number;
            paymentStatusCounts?: {
                [key: string]: number;
            };
            totalDebt?: number;
            /** Format: int32 */
            debtors?: number;
            riskCounts?: {
                [key: string]: number;
            };
            topRisk?: components["schemas"]["RiskRow"][];
            groups?: components["schemas"]["GroupSummary"][];
        };
        ApiResponseAdminDashboard: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["AdminDashboard"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GroupSummary: {
            /** Format: uuid */
            groupId?: string;
            name?: string;
            courseName?: string;
            /** Format: int32 */
            students?: number;
            attendancePercent?: number;
            averageGrade?: number;
            paymentStatusCounts?: {
                [key: string]: number;
            };
            riskCounts?: {
                [key: string]: number;
            };
        };
    };
    responses: never;
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    recalculate: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseRiskRunResult"];
                };
            };
        };
    };
    student: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentStats"];
                };
            };
            /** @description Not your student or child */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentStats"];
                };
            };
        };
    };
    history: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListRiskRow"];
                };
            };
            /** @description Not your student */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListRiskRow"];
                };
            };
        };
    };
    students: {
        parameters: {
            query?: {
                level?: "GREEN" | "YELLOW" | "RED";
                groupId?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListRiskRow"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListRiskRow"];
                };
            };
        };
    };
    attendance: {
        parameters: {
            query?: {
                groupId?: string;
                from?: string;
                to?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttendanceReport"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttendanceReport"];
                };
            };
        };
    };
    group: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupStats"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupStats"];
                };
            };
        };
    };
    teacher: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseTeacherDashboard"];
                };
            };
        };
    };
    student_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentStats"];
                };
            };
        };
    };
    parent: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                studentId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentStats"];
                };
            };
            /** @description Not your child */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentStats"];
                };
            };
        };
    };
    admin: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAdminDashboard"];
                };
            };
        };
    };
}
