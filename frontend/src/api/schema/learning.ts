// Generated from /v3/api-docs/learning by scripts/generate-api.mjs. Do not edit by hand.
export interface paths {
    "/api/v1/submissions/{id}/grade": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** Grade the assignment of this student (score from 0 to max score) */
        put: operations["grade"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/attempts/{attemptId}/answers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** Auto-save answers of a running attempt */
        put: operations["saveAnswers"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/assignments/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Get an assignment (group members) */
        get: operations["get"];
        /** Update an assignment */
        put: operations["update"];
        post?: never;
        /** Delete an assignment that has no submissions or attempts */
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/quizzes/{quizId}/attempts": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Start an attempt (or get the running one); the timer runs on the server */
        post: operations["start"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/grades": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Put a grade typed in by the teacher (exam by default) */
        post: operations["create"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/assignments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** List assignments of a group (group members) */
        get: operations["list"];
        put?: never;
        /** Create an assignment (FILE, TEXT, LINK or QUIZ) in own group */
        post: operations["create_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/attempts/{attemptId}/submit": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /** Submit an attempt (idempotent) */
        post: operations["submit"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/assignments/{assignmentId}/submissions": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Latest submission of every student (filters: late, graded) */
        get: operations["list_1"];
        put?: never;
        /** Submit an answer (multipart: file, text or link). Every submission is a new version */
        post: operations["submit_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/assignments/{assignmentId}/quiz": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Get the quiz of a QUIZ assignment. Students never get the correct answers */
        get: operations["getByAssignment"];
        put?: never;
        /** Create the quiz of a QUIZ assignment (single choice, one correct option per question) */
        post: operations["create_2"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/submissions/{id}/file": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Download the file of a submission */
        get: operations["file"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/students/{studentId}/grades": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Grades of a student with final grade per group (filter: groupId) */
        get: operations["studentGrades"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/quizzes/{quizId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Get a quiz. Students never get the correct answers */
        get: operations["get_1"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/gradebook": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Gradebook: every student with component averages and final grade */
        get: operations["gradebook"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/grades/{gradeId}/history": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Change log of a grade */
        get: operations["history"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/attempts/{attemptId}/result": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Result of a submitted attempt (score only, no correct answers) */
        get: operations["result"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/assignments/{assignmentId}/submissions/mine": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Own submissions of the current student for an assignment (every version, oldest first) */
        get: operations["mine"];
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
        GradeSubmissionRequest: {
            score: number;
        };
        ApiResponseSubmissionResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["SubmissionResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        FieldErrorDetail: {
            field?: string;
            message?: string;
        };
        SubmissionResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            assignmentId?: string;
            /** Format: uuid */
            studentId?: string;
            studentName?: string;
            /** Format: int32 */
            version?: number;
            textContent?: string;
            link?: string;
            fileName?: string;
            contentType?: string;
            /** Format: int64 */
            sizeBytes?: number;
            /** Format: date-time */
            submittedAt?: string;
            late?: boolean;
            gradePercent?: number;
        };
        Answer: {
            /** Format: uuid */
            questionId: string;
            /** Format: uuid */
            optionId: string;
        };
        AnswersRequest: {
            answers: components["schemas"]["Answer"][];
        };
        ApiResponseAttemptResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["AttemptResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        AttemptResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            quizId?: string;
            /** @enum {string} */
            status?: "IN_PROGRESS" | "SUBMITTED" | "AUTO_SUBMITTED";
            /** Format: date-time */
            startedAt?: string;
            /** Format: date-time */
            deadlineAt?: string;
            /** Format: int64 */
            secondsLeft?: number;
            answers?: {
                [key: string]: string;
            };
        };
        AssignmentRequest: {
            title: string;
            description?: string;
            /** @enum {string} */
            type: "FILE" | "TEXT" | "LINK" | "QUIZ";
            /** Format: date-time */
            deadline: string;
            maxScore: number;
            /** @enum {string} */
            component?: "ASSIGNMENT" | "EXAM" | "QUIZ";
        };
        ApiResponseAssignmentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["AssignmentResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        AssignmentResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            groupId?: string;
            title?: string;
            description?: string;
            /** @enum {string} */
            type?: "FILE" | "TEXT" | "LINK" | "QUIZ";
            /** Format: date-time */
            deadline?: string;
            maxScore?: number;
            /** @enum {string} */
            component?: "ASSIGNMENT" | "EXAM" | "QUIZ";
        };
        ManualGradeRequest: {
            /** Format: uuid */
            studentId: string;
            /** @enum {string} */
            component?: "ASSIGNMENT" | "EXAM" | "QUIZ";
            title: string;
            valuePercent: number;
        };
        ApiResponseGradeResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GradeResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GradeResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            studentId?: string;
            /** Format: uuid */
            groupId?: string;
            /** @enum {string} */
            component?: "ASSIGNMENT" | "EXAM" | "QUIZ";
            /** @enum {string} */
            sourceType?: "ASSIGNMENT" | "QUIZ" | "MANUAL";
            /** Format: uuid */
            sourceId?: string;
            title?: string;
            valuePercent?: number;
            /** Format: uuid */
            gradedBy?: string;
            /** Format: date-time */
            updatedAt?: string;
        };
        ApiResponseAttemptResultResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["AttemptResultResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        AttemptResultResponse: {
            /** Format: uuid */
            attemptId?: string;
            /** Format: uuid */
            quizId?: string;
            /** Format: uuid */
            studentId?: string;
            /** @enum {string} */
            status?: "IN_PROGRESS" | "SUBMITTED" | "AUTO_SUBMITTED";
            /** Format: date-time */
            startedAt?: string;
            /** Format: date-time */
            finishedAt?: string;
            /** Format: int32 */
            correctCount?: number;
            /** Format: int32 */
            totalQuestions?: number;
            scorePercent?: number;
        };
        OptionRequest: {
            text: string;
            correct?: boolean;
        };
        QuestionRequest: {
            text: string;
            options: components["schemas"]["OptionRequest"][];
        };
        QuizRequest: {
            /** Format: int32 */
            timeLimitMin: number;
            /** Format: int32 */
            maxAttempts: number;
            questions: components["schemas"]["QuestionRequest"][];
        };
        ApiResponseTeacherQuizResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["TeacherQuizResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        Option: {
            /** Format: uuid */
            id?: string;
            text?: string;
            correct?: boolean;
        };
        Question: {
            /** Format: uuid */
            id?: string;
            text?: string;
            options?: components["schemas"]["Option"][];
        };
        TeacherQuizResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            assignmentId?: string;
            /** Format: int32 */
            timeLimitMin?: number;
            /** Format: int32 */
            maxAttempts?: number;
            questions?: components["schemas"]["Question"][];
        };
        ApiResponseStudentGradesResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["StudentGradesResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        FinalGradeResponse: {
            schemeCode?: string;
            componentAverages?: {
                [key: string]: number;
            };
            percent?: number;
            grade?: string;
        };
        GroupGrades: {
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            courseName?: string;
            finalGrade?: components["schemas"]["FinalGradeResponse"];
            grades?: components["schemas"]["GradeResponse"][];
        };
        StudentGradesResponse: {
            /** Format: uuid */
            studentId?: string;
            groups?: components["schemas"]["GroupGrades"][];
        };
        ApiResponseObject: {
            success?: boolean;
            message?: string;
            data?: unknown;
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        ApiResponseGradebookResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GradebookResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GradebookResponse: {
            /** Format: uuid */
            groupId?: string;
            groupName?: string;
            weights?: {
                [key: string]: number;
            };
            students?: components["schemas"]["Row"][];
        };
        Row: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** Format: int32 */
            gradeCount?: number;
            finalGrade?: components["schemas"]["FinalGradeResponse"];
        };
        ApiResponsePageResponseAssignmentResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["PageResponseAssignmentResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        PageResponseAssignmentResponse: {
            content?: components["schemas"]["AssignmentResponse"][];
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
        ApiResponseListGradeHistoryResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["GradeHistoryResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        GradeHistoryResponse: {
            oldValue?: number;
            newValue?: number;
            /** Format: uuid */
            changedBy?: string;
            /** Format: date-time */
            changedAt?: string;
        };
        ApiResponseListSubmissionResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["SubmissionResponse"][];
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
    grade: {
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
                "application/json": components["schemas"]["GradeSubmissionRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubmissionResponse"];
                };
            };
            /** @description Score above max score */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubmissionResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubmissionResponse"];
                };
            };
        };
    };
    saveAnswers: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AnswersRequest"];
            };
        };
        responses: {
            /** @description Saved */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttemptResponse"];
                };
            };
            /** @description Time is over or already submitted */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttemptResponse"];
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
                    "application/json": components["schemas"]["ApiResponseAssignmentResponse"];
                };
            };
            /** @description Not found */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAssignmentResponse"];
                };
            };
        };
    };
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
                "application/json": components["schemas"]["AssignmentRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAssignmentResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAssignmentResponse"];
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
            /** @description Already in use */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    start: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                quizId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description Started */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttemptResponse"];
                };
            };
            /** @description No attempts left */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttemptResponse"];
                };
            };
        };
    };
    create: {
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
                "application/json": components["schemas"]["ManualGradeRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGradeResponse"];
                };
            };
            /** @description Student is not in the group */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGradeResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGradeResponse"];
                };
            };
        };
    };
    list: {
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
                    "application/json": components["schemas"]["ApiResponsePageResponseAssignmentResponse"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponsePageResponseAssignmentResponse"];
                };
            };
        };
    };
    create_1: {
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
                "application/json": components["schemas"]["AssignmentRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAssignmentResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAssignmentResponse"];
                };
            };
        };
    };
    submit: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                attemptId: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description Result */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttemptResultResponse"];
                };
            };
        };
    };
    list_1: {
        parameters: {
            query?: {
                late?: boolean;
                graded?: boolean;
            };
            header?: never;
            path: {
                assignmentId: string;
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
                    "application/json": components["schemas"]["ApiResponseListSubmissionResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListSubmissionResponse"];
                };
            };
        };
    };
    submit_1: {
        parameters: {
            query?: {
                text?: string;
                link?: string;
            };
            header?: never;
            path: {
                assignmentId: string;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "multipart/form-data": {
                    /** Format: binary */
                    file?: string;
                };
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubmissionResponse"];
                };
            };
            /** @description Wrong content, size or type */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubmissionResponse"];
                };
            };
            /** @description Not a student of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseSubmissionResponse"];
                };
            };
        };
    };
    getByAssignment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                assignmentId: string;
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
                    "application/json": components["schemas"]["ApiResponseObject"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseObject"];
                };
            };
            /** @description No quiz for this assignment yet */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseObject"];
                };
            };
        };
    };
    create_2: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                assignmentId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["QuizRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseTeacherQuizResponse"];
                };
            };
            /** @description Not a QUIZ assignment or wrong options */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseTeacherQuizResponse"];
                };
            };
            /** @description Quiz already exists */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseTeacherQuizResponse"];
                };
            };
        };
    };
    file: {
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
            /** @description File */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
            /** @description Not your submission */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
            /** @description No file */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
        };
    };
    studentGrades: {
        parameters: {
            query?: {
                groupId?: string;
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
                    "application/json": components["schemas"]["ApiResponseStudentGradesResponse"];
                };
            };
            /** @description Not your student */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStudentGradesResponse"];
                };
            };
        };
    };
    get_1: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                quizId: string;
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
                    "application/json": components["schemas"]["ApiResponseObject"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseObject"];
                };
            };
        };
    };
    gradebook: {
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
                    "application/json": components["schemas"]["ApiResponseGradebookResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseGradebookResponse"];
                };
            };
        };
    };
    history: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                gradeId: string;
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
                    "application/json": components["schemas"]["ApiResponseListGradeHistoryResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListGradeHistoryResponse"];
                };
            };
        };
    };
    result: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                attemptId: string;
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
                    "application/json": components["schemas"]["ApiResponseAttemptResultResponse"];
                };
            };
            /** @description Not submitted yet */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseAttemptResultResponse"];
                };
            };
        };
    };
    mine: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                assignmentId: string;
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
                    "application/json": components["schemas"]["ApiResponseListSubmissionResponse"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListSubmissionResponse"];
                };
            };
        };
    };
}
