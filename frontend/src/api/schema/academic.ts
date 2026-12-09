// Generated from /v3/api-docs/academic by scripts/generate-api.mjs. Do not edit by hand.
export interface paths {
    "/api/v1/subjects/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** Update a subject */
        put: operations["update"];
        post?: never;
        /** Delete a subject without courses */
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/lessons/{lessonId}/attendance": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Attendance of a lesson */
        get: operations["forLesson"];
        /** Save attendance of a lesson in bulk (PRESENT, ABSENT, LATE) */
        put: operations["mark"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/lessons/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** Edit a lesson */
        put: operations["update_1"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Get a group with its schedule */
        get: operations["get"];
        /** Update a group (capacity can not drop below enrolled students) */
        put: operations["update_2"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{id}/schedule": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** Replace the weekly schedule of a group */
        put: operations["replaceSchedule"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/courses/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Get a course */
        get: operations["get_1"];
        /** Update a course */
        put: operations["update_3"];
        post?: never;
        /** Delete a course without groups */
        delete: operations["delete_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/subjects": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** List subjects (filter: q) */
        get: operations["list"];
        put?: never;
        /** Create a subject */
        post: operations["create"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** List groups (filters: courseId, teacherId, status, q). Teachers see only their own groups */
        get: operations["list_1"];
        put?: never;
        /** Create a group */
        post: operations["create_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/lessons": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Lessons of a group (filters: from, to) */
        get: operations["list_2"];
        put?: never;
        /** Add a lesson */
        post: operations["create_2"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/enrollments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Enroll a student (atomic seat reservation) */
        post: operations["enroll"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/grading-schemes": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** List grading schemes */
        get: operations["list_3"];
        put?: never;
        /** Create a grading scheme (thresholds in config) */
        post: operations["create_3"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/courses": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** List courses (filters: subjectId, q) */
        get: operations["list_4"];
        put?: never;
        /** Create a course with grading scheme, weights and monthly price */
        post: operations["create_4"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/enrollments/{id}/status": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /** Freeze, reactivate or close an enrollment */
        patch: operations["changeStatus"];
        trace?: never;
    };
    "/api/v1/students/{studentId}/attendance": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Attendance history and rate of a student (filters: groupId, from, to) */
        get: operations["forStudent"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/students": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Students of a group (with payment badge) */
        get: operations["students"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/enrollments/{studentId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /** Remove a student from a group (status LEFT) */
        delete: operations["leave"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        SubjectRequest: {
            name: string;
            description?: string;
        };
        ApiResponseSubjectResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["SubjectResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        FieldErrorDetail: {
            field?: string;
            message?: string;
        };
        SubjectResponse: {
            /** Format: uuid */
            id?: string;
            name?: string;
            description?: string;
        };
        AttendanceEntry: {
            /** Format: uuid */
            studentId: string;
            /** @enum {string} */
            status: "PRESENT" | "ABSENT" | "LATE";
        };
        AttendanceMarkRequest: {
            entries: components["schemas"]["AttendanceEntry"][];
        };
        ApiResponseListAttendanceResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["AttendanceResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        AttendanceResponse: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** @enum {string} */
            status?: "PRESENT" | "ABSENT" | "LATE";
        };
        LessonRequest: {
            /** Format: date */
            lessonDate: string;
            topic: string;
        };
        ApiResponseLessonResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["LessonResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        LessonResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            groupId?: string;
            /** Format: date */
            lessonDate?: string;
            topic?: string;
        };
        GroupRequest: {
            /** Format: uuid */
            courseId: string;
            /** Format: uuid */
            teacherId: string;
            name: string;
            room?: string;
            /** Format: int32 */
            capacity: number;
            /** @enum {string} */
            status: "FORMING" | "ACTIVE" | "CLOSED";
        };
        ApiResponseGroupResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GroupResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GroupResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            courseId?: string;
            courseName?: string;
            /** Format: uuid */
            teacherId?: string;
            name?: string;
            room?: string;
            /** Format: int32 */
            capacity?: number;
            /** Format: int32 */
            enrolledCount?: number;
            /** @enum {string} */
            status?: "FORMING" | "ACTIVE" | "CLOSED";
            schedule?: components["schemas"]["ScheduleSlot"][];
        };
        ScheduleSlot: {
            /** @enum {string} */
            weekday: "MONDAY" | "TUESDAY" | "WEDNESDAY" | "THURSDAY" | "FRIDAY" | "SATURDAY" | "SUNDAY";
            startTime: string;
            endTime: string;
        };
        ScheduleRequest: {
            slots: components["schemas"]["ScheduleSlot"][];
        };
        CourseRequest: {
            /** Format: uuid */
            subjectId: string;
            name: string;
            /** Format: uuid */
            gradingSchemeId: string;
            weights: {
                [key: string]: number;
            };
            monthlyPrice: number;
        };
        ApiResponseCourseResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["CourseResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        CourseResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            subjectId?: string;
            subjectName?: string;
            name?: string;
            /** Format: uuid */
            gradingSchemeId?: string;
            /** @enum {string} */
            gradingSchemeCode?: "POINTS_100" | "FIVE_SCALE" | "CEFR" | "PASS_FAIL";
            weights?: {
                [key: string]: number;
            };
            monthlyPrice?: number;
        };
        EnrollRequest: {
            /** Format: uuid */
            studentId: string;
            /** Format: date */
            joinedAt?: string;
        };
        ApiResponseEnrollmentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["EnrollmentResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        EnrollmentResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            groupId?: string;
            /** Format: uuid */
            studentId?: string;
            /** @enum {string} */
            status?: "ACTIVE" | "FROZEN" | "LEFT";
            /** Format: date */
            joinedAt?: string;
            /** Format: date */
            leftAt?: string;
        };
        GradingSchemeRequest: {
            /** @enum {string} */
            code: "POINTS_100" | "FIVE_SCALE" | "CEFR" | "PASS_FAIL";
            name: string;
            config?: components["schemas"]["JsonNode"];
        };
        JsonNode: unknown;
        ApiResponseGradingSchemeResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GradingSchemeResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GradingSchemeResponse: {
            /** Format: uuid */
            id?: string;
            /** @enum {string} */
            code?: "POINTS_100" | "FIVE_SCALE" | "CEFR" | "PASS_FAIL";
            name?: string;
            config?: components["schemas"]["JsonNode"];
        };
        EnrollmentStatusRequest: {
            /** @enum {string} */
            status: "ACTIVE" | "FROZEN" | "LEFT";
        };
        ApiResponsePageResponseSubjectResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseSubjectResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponseSubjectResponse: {
            content?: components["schemas"]["SubjectResponse"][];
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
        ApiResponseStudentAttendanceResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["StudentAttendanceResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        AttendanceSummary: {
            /** Format: int64 */
            total?: number;
            /** Format: int64 */
            present?: number;
            /** Format: int64 */
            late?: number;
            /** Format: int64 */
            absent?: number;
            percent?: number;
        };
        StudentAttendanceRecord: {
            /** Format: uuid */
            lessonId?: string;
            /** Format: uuid */
            groupId?: string;
            /** Format: date */
            lessonDate?: string;
            topic?: string;
            /** @enum {string} */
            status?: "PRESENT" | "ABSENT" | "LATE";
        };
        StudentAttendanceResponse: {
            /** Format: uuid */
            studentId?: string;
            summary?: components["schemas"]["AttendanceSummary"];
            records?: components["schemas"]["StudentAttendanceRecord"][];
        };
        ApiResponsePageResponseGroupResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseGroupResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponseGroupResponse: {
            content?: components["schemas"]["GroupResponse"][];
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
        ApiResponseListGroupStudentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GroupStudentResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GroupStudentResponse: {
            /** Format: uuid */
            enrollmentId?: string;
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** @enum {string} */
            status?: "ACTIVE" | "FROZEN" | "LEFT";
            /** Format: date */
            joinedAt?: string;
            paymentStatus?: string;
        };
        ApiResponsePageResponseLessonResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseLessonResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponseLessonResponse: {
            content?: components["schemas"]["LessonResponse"][];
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
        ApiResponsePageResponseGradingSchemeResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseGradingSchemeResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponseGradingSchemeResponse: {
            content?: components["schemas"]["GradingSchemeResponse"][];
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
        ApiResponsePageResponseCourseResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseCourseResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponseCourseResponse: {
            content?: components["schemas"]["CourseResponse"][];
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
    };
    responses: never;
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    update: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SubjectRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubjectResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubjectResponse"];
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
            /** @description Has courses */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    forLesson: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                lessonId: string;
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
                    "application/json": components["schemas"]["ApiResponseListAttendanceResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListAttendanceResponse"];
                };
            };
        };
    };
    mark: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                lessonId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AttendanceMarkRequest"];
            };
        };
        responses: {
            /** @description Saved */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListAttendanceResponse"];
                };
            };
            /** @description Student not in group */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListAttendanceResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListAttendanceResponse"];
                };
            };
        };
    };
    update_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LessonRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseLessonResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseLessonResponse"];
                };
            };
        };
    };
    get: {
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
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
        };
    };
    update_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GroupRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description Validation error */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
        };
    };
    replaceSchedule: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ScheduleRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description End time before start time */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
        };
    };
    get_1: {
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
                    "application/json": components["schemas"]["ApiResponseCourseResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseCourseResponse"];
                };
            };
        };
    };
    update_3: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CourseRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseCourseResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseCourseResponse"];
                };
            };
        };
    };
    delete_1: {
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
            /** @description Has groups */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    list: {
        parameters: {
            query?: {
                q?: string;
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
                    "application/json": components["schemas"]["ApiResponsePageResponseSubjectResponse"];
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
                "application/json": components["schemas"]["SubjectRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubjectResponse"];
                };
            };
            /** @description Name taken */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubjectResponse"];
                };
            };
        };
    };
    list_1: {
        parameters: {
            query?: {
                courseId?: string;
                teacherId?: string;
                status?: "FORMING" | "ACTIVE" | "CLOSED";
                q?: string;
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
                    "application/json": components["schemas"]["ApiResponsePageResponseGroupResponse"];
                };
            };
        };
    };
    create_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GroupRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
            /** @description Validation error or teacher is not active */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGroupResponse"];
                };
            };
        };
    };
    list_2: {
        parameters: {
            query?: {
                from?: string;
                to?: string;
                /** @description Zero-based page index (0..N) */
                page?: number;
                /** @description The size of the page to be returned */
                size?: number;
                /** @description Sorting criteria in the format: property,(asc|desc). Default sort order is ascending. Multiple sort criteria are supported. */
                sort?: string[];
            };
            header?: never;
            path: {
                groupId: string;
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
                    "application/json": components["schemas"]["ApiResponsePageResponseLessonResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponsePageResponseLessonResponse"];
                };
            };
        };
    };
    create_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LessonRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseLessonResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseLessonResponse"];
                };
            };
        };
    };
    enroll: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EnrollRequest"];
            };
        };
        responses: {
            /** @description Enrolled */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseEnrollmentResponse"];
                };
            };
            /** @description Group full or already enrolled */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseEnrollmentResponse"];
                };
            };
        };
    };
    list_3: {
        parameters: {
            query?: {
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
                    "application/json": components["schemas"]["ApiResponsePageResponseGradingSchemeResponse"];
                };
            };
        };
    };
    create_3: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["GradingSchemeRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGradingSchemeResponse"];
                };
            };
            /** @description Name taken */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGradingSchemeResponse"];
                };
            };
        };
    };
    list_4: {
        parameters: {
            query?: {
                subjectId?: string;
                q?: string;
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
                    "application/json": components["schemas"]["ApiResponsePageResponseCourseResponse"];
                };
            };
        };
    };
    create_4: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CourseRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseCourseResponse"];
                };
            };
            /** @description Weights do not add up to 100 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseCourseResponse"];
                };
            };
        };
    };
    changeStatus: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                id: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EnrollmentStatusRequest"];
            };
        };
        responses: {
            /** @description Changed */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseEnrollmentResponse"];
                };
            };
            /** @description No free seat to reactivate */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseEnrollmentResponse"];
                };
            };
        };
    };
    forStudent: {
        parameters: {
            query?: {
                groupId?: string;
                from?: string;
                to?: string;
            };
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
                    "application/json": components["schemas"]["ApiResponseStudentAttendanceResponse"];
                };
            };
            /** @description Not your student */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentAttendanceResponse"];
                };
            };
        };
    };
    students: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupId: string;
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
                    "application/json": components["schemas"]["ApiResponseListGroupStudentResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListGroupStudentResponse"];
                };
            };
        };
    };
    leave: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                groupId: string;
                studentId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description Left */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseEnrollmentResponse"];
                };
            };
            /** @description Not enrolled */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseEnrollmentResponse"];
                };
            };
        };
    };
}
