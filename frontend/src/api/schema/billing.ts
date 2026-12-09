// Generated from /v3/api-docs/billing by scripts/generate-api.mjs. Do not edit by hand.
export interface paths {
    "/api/v1/tariffs": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Monthly price of every group: course price, current price and overrides */
        get: operations["list"];
        put?: never;
        /** Set a group's monthly price from a period (YYYY-MM) on */
        post: operations["create"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/payments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Search payments (filters: studentId, from, to, method) */
        get: operations["search"];
        put?: never;
        /** Record a payment; it closes the oldest charges first (FIFO). A repeated Idempotency-Key returns the first payment */
        post: operations["create_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/discounts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Discounts of a student */
        get: operations["list_1"];
        put?: never;
        /** Give a student a discount in percent for a date range (applies to new charges) */
        post: operations["create_2"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/billing/statuses/recalculate": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Recalculate charge statuses now (the daily 00:30 run) */
        post: operations["recalculateStatuses"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/billing/charges": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Create the monthly charges of a period (YYYY-MM, not in the future); existing ones are kept */
        post: operations["createCharges"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/students/{studentId}/payments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Payments of a student */
        get: operations["payments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/students/{studentId}/payment-calendar": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Monthly charges of a student with status (payment calendar) */
        get: operations["calendar"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/students/{studentId}/debt": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Total debt, credit and open charges of a student */
        get: operations["debt"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/payments/{id}/receipt": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Receipt of a payment as PDF */
        get: operations["receipt"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/payments/status": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Payment badges of a group for a period. Teachers get no amounts */
        get: operations["status"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/payments/debtors": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Debtors: overdue charges (filters: groupId, period, minDays) */
        get: operations["debtors"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/payments/debtors/export": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Debtors as an Excel file */
        get: operations["export"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/discounts/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /** Remove a discount (charges already created keep their amount) */
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        TariffRequest: {
            /** Format: uuid */
            groupId: string;
            monthlyPrice: number;
            validFrom: string;
            note?: string;
        };
        ApiResponseTariffResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["TariffResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        FieldErrorDetail: {
            field?: string;
            message?: string;
        };
        Override: {
            /** Format: uuid */
            id?: string;
            monthlyPrice?: number;
            validFrom?: string;
            note?: string;
        };
        TariffResponse: {
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            courseName?: string;
            coursePrice?: number;
            currentPrice?: number;
            overrides?: components["schemas"]["Override"][];
        };
        PaymentRequest: {
            /** Format: uuid */
            studentId: string;
            amount: number;
            /** @enum {string} */
            method: "CASH" | "CARD" | "TRANSFER";
            /** Format: date-time */
            paidAt?: string;
            note?: string;
        };
        Allocation: {
            /** Format: uuid */
            chargeId?: string;
            period?: string;
            amount?: number;
        };
        ApiResponsePaymentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PaymentResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PaymentResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            studentId?: string;
            studentName?: string;
            amount?: number;
            unallocated?: number;
            /** @enum {string} */
            method?: "CASH" | "CARD" | "TRANSFER";
            /** Format: date-time */
            paidAt?: string;
            /** Format: uuid */
            receivedBy?: string;
            note?: string;
            allocations?: components["schemas"]["Allocation"][];
        };
        DiscountRequest: {
            /** Format: uuid */
            studentId: string;
            /** @enum {string} */
            type: "SIBLING" | "SOCIAL" | "LOYALTY" | "OTHER";
            percent: number;
            /** Format: date */
            validFrom: string;
            /** Format: date */
            validUntil?: string;
            note?: string;
        };
        ApiResponseDiscountResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["DiscountResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        DiscountResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            studentId?: string;
            /** @enum {string} */
            type?: "SIBLING" | "SOCIAL" | "LOYALTY" | "OTHER";
            percent?: number;
            /** Format: date */
            validFrom?: string;
            /** Format: date */
            validUntil?: string;
            note?: string;
        };
        ApiResponseMapStringInteger: {
            success?: boolean;
            message?: string;
            data?: {
                [key: string]: number;
            };
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        ApiResponseListTariffResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["TariffResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        ApiResponseListPaymentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PaymentResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        ApiResponseListChargeResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["ChargeResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        ChargeResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            enrollmentId?: string;
            /** Format: uuid */
            studentId?: string;
            /** Format: uuid */
            groupId?: string;
            period?: string;
            baseAmount?: number;
            discountAmount?: number;
            amount?: number;
            paidAmount?: number;
            debt?: number;
            /** Format: date */
            dueDate?: string;
            /** @enum {string} */
            status?: "FROZEN" | "PAID" | "OVERDUE" | "PARTIAL" | "PENDING";
            /** Format: int64 */
            overdueDays?: number;
        };
        ApiResponseStudentDebtResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["StudentDebtResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        StudentDebtResponse: {
            /** Format: uuid */
            studentId?: string;
            totalDebt?: number;
            credit?: number;
            /** Format: int64 */
            maxOverdueDays?: number;
            openCharges?: components["schemas"]["ChargeResponse"][];
        };
        ApiResponsePageResponsePaymentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponsePaymentResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponsePaymentResponse: {
            content?: components["schemas"]["PaymentResponse"][];
            /** Format: int32 */
            page?: number;
            /** Format: int32 */
            size?: number;
            /** Format: int64 */
            totalElements?: number;
            /** Format: int32 */
            totalPages?: number;
            first?: boolean;
            last?: boolean;
        };
        ApiResponseListStatusRow: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["StatusRow"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        StatusRow: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** Format: uuid */
            groupId?: string;
            period?: string;
            /** @enum {string} */
            status?: "FROZEN" | "PAID" | "OVERDUE" | "PARTIAL" | "PENDING";
            debt?: number;
            /** Format: int64 */
            overdueDays?: number;
        };
        ApiResponsePageResponseDebtorRow: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseDebtorRow"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        DebtorRow: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            period?: string;
            amount?: number;
            paid?: number;
            debt?: number;
            /** Format: date */
            dueDate?: string;
            /** Format: int64 */
            overdueDays?: number;
        };
        PageResponseDebtorRow: {
            content?: components["schemas"]["DebtorRow"][];
            /** Format: int32 */
            page?: number;
            /** Format: int32 */
            size?: number;
            /** Format: int64 */
            totalElements?: number;
            /** Format: int32 */
            totalPages?: number;
            first?: boolean;
            last?: boolean;
        };
        ApiResponseListDiscountResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["DiscountResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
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
    list: {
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
                    "application/json": components["schemas"]["ApiResponseListTariffResponse"];
                };
            };
        };
    };
    create: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["TariffRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseTariffResponse"];
                };
            };
            /** @description Tariff for this period exists */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseTariffResponse"];
                };
            };
        };
    };
    search: {
        parameters: {
            query?: {
                studentId?: string;
                from?: string;
                to?: string;
                method?: "CASH" | "CARD" | "TRANSFER";
                /** @description Zero-based page index (0..N) */
                page?: number;
                /** @description The size of the page to be returned */
                size?: number;
                /** @description Sorting criteria in the format: property,(asc|desc). Default sort order is ascending. Multiple sort criteria are supported. */
                sort?: string[];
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
                    "application/json": components["schemas"]["ApiResponsePageResponsePaymentResponse"];
                };
            };
        };
    };
    create_1: {
        parameters: {
            query?: never;
            header: {
                "Idempotency-Key": string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PaymentRequest"];
            };
        };
        responses: {
            /** @description Same key seen before; stored payment returned */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponsePaymentResponse"];
                };
            };
            /** @description Recorded */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponsePaymentResponse"];
                };
            };
            /** @description Missing Idempotency-Key or validation error */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponsePaymentResponse"];
                };
            };
            /** @description Key reused for a different payment */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponsePaymentResponse"];
                };
            };
        };
    };
    list_1: {
        parameters: {
            query: {
                studentId: string;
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
                    "application/json": components["schemas"]["ApiResponseListDiscountResponse"];
                };
            };
        };
    };
    create_2: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["DiscountRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseDiscountResponse"];
                };
            };
            /** @description Validation error */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseDiscountResponse"];
                };
            };
        };
    };
    recalculateStatuses: {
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
                    "application/json": components["schemas"]["ApiResponseMapStringInteger"];
                };
            };
        };
    };
    createCharges: {
        parameters: {
            query: {
                period: string;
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
                    "application/json": components["schemas"]["ApiResponseMapStringInteger"];
                };
            };
            /** @description Period is in the future */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseMapStringInteger"];
                };
            };
        };
    };
    payments: {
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
                    "application/json": components["schemas"]["ApiResponseListPaymentResponse"];
                };
            };
            /** @description Not your student */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListPaymentResponse"];
                };
            };
        };
    };
    calendar: {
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
                    "application/json": components["schemas"]["ApiResponseListChargeResponse"];
                };
            };
            /** @description Not your student */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListChargeResponse"];
                };
            };
        };
    };
    debt: {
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
                    "application/json": components["schemas"]["ApiResponseStudentDebtResponse"];
                };
            };
            /** @description Not your student */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentDebtResponse"];
                };
            };
        };
    };
    receipt: {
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
            /** @description PDF */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
            /** @description Not your payment */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
        };
    };
    status: {
        parameters: {
            query?: {
                groupId?: string;
                period?: string;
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
                    "application/json": components["schemas"]["ApiResponseListStatusRow"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListStatusRow"];
                };
            };
        };
    };
    debtors: {
        parameters: {
            query?: {
                groupId?: string;
                period?: string;
                minDays?: number;
                /** @description Zero-based page index (0..N) */
                page?: number;
                /** @description The size of the page to be returned */
                size?: number;
                /** @description Sorting criteria in the format: property,(asc|desc). Default sort order is ascending. Multiple sort criteria are supported. */
                sort?: string[];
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
                    "application/json": components["schemas"]["ApiResponsePageResponseDebtorRow"];
                };
            };
        };
    };
    export: {
        parameters: {
            query?: {
                groupId?: string;
                period?: string;
                minDays?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description XLSX */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
        };
    };
    delete: {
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
            /** @description Deleted */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
}
