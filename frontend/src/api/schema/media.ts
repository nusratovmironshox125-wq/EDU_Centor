// Generated from /v3/api-docs/media by scripts/generate-api.mjs. Do not edit by hand.
export interface paths {
    "/api/v1/videos/{id}/progress": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /** Player report, every 10 seconds. Saved to the database within a minute */
        put: operations["record"];
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/videos": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Videos of a group, newest first */
        get: operations["list"];
        put?: never;
        /** Add a YouTube or Vimeo video by link (JSON) */
        post: operations["upload"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/groups/{groupId}/materials": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Materials of a group, newest first */
        get: operations["list_1"];
        put?: never;
        /** Upload a lesson material (multipart: file, title, lessonId). Up to 50 MB */
        post: operations["upload_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/videos/{id}/stream-url": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Signed link (10 minutes) or YouTube/Vimeo link, plus the position to resume from */
        get: operations["streamUrl"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/videos/{id}/analytics": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Viewers, completions, drop-off by minute and progress of every student */
        get: operations["analytics"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/materials/{id}/download": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** Download a material */
        get: operations["download"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/videos/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /** Delete a video with its file, progress and statistics */
        delete: operations["delete"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/v1/materials/{id}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /** Delete a material and its file */
        delete: operations["delete_1"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        ProgressRequest: {
            /** Format: int32 */
            positionSec: number;
            /** Format: int32 */
            durationSec?: number;
        };
        ApiResponseProgressResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["ProgressResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        FieldErrorDetail: {
            field?: string;
            message?: string;
        };
        ProgressResponse: {
            /** Format: uuid */
            videoId?: string;
            /** Format: int32 */
            positionSec?: number;
            watchedPercent?: number;
            completed?: boolean;
        };
        ApiResponseVideoResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["VideoResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        VideoResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            groupId?: string;
            /** Format: uuid */
            lessonId?: string;
            title?: string;
            /** @enum {string} */
            source?: "UPLOAD" | "EXTERNAL_URL";
            contentType?: string;
            /** Format: int64 */
            sizeBytes?: number;
            /** Format: int32 */
            durationSec?: number;
            /** @enum {string} */
            status?: "READY";
            /** Format: uuid */
            uploadedBy?: string;
            /** Format: date-time */
            createdAt?: string;
        };
        ExternalVideoRequest: {
            title: string;
            url: string;
            /** Format: uuid */
            lessonId?: string;
            /** Format: int32 */
            durationSec?: number;
        };
        ApiResponseMaterialResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["MaterialResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        MaterialResponse: {
            /** Format: uuid */
            id?: string;
            /** Format: uuid */
            groupId?: string;
            /** Format: uuid */
            lessonId?: string;
            title?: string;
            fileName?: string;
            contentType?: string;
            /** Format: int64 */
            sizeBytes?: number;
            /** Format: uuid */
            uploadedBy?: string;
            /** Format: date-time */
            createdAt?: string;
        };
        ApiResponseStreamUrlResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["StreamUrlResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        StreamUrlResponse: {
            /** Format: uuid */
            videoId?: string;
            /** @enum {string} */
            source?: "UPLOAD" | "EXTERNAL_URL";
            url?: string;
            /** Format: date-time */
            expiresAt?: string;
            /** Format: int32 */
            durationSec?: number;
            /** Format: int32 */
            resumePositionSec?: number;
        };
        ApiResponseVideoAnalyticsResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["VideoAnalyticsResponse"];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        BucketPoint: {
            /** Format: int32 */
            minute?: number;
            /** Format: int32 */
            viewers?: number;
        };
        StudentProgressRow: {
            /** Format: uuid */
            studentId?: string;
            fullName?: string;
            /** Format: int32 */
            lastPositionSec?: number;
            maxWatchedPercent?: number;
            completed?: boolean;
            /** Format: date-time */
            lastWatchedAt?: string;
        };
        VideoAnalyticsResponse: {
            /** Format: uuid */
            videoId?: string;
            title?: string;
            /** Format: int32 */
            durationSec?: number;
            /** Format: int32 */
            studentsInGroup?: number;
            /** Format: int32 */
            viewers?: number;
            /** Format: int32 */
            completedCount?: number;
            averageWatchedPercent?: number;
            buckets?: components["schemas"]["BucketPoint"][];
            students?: components["schemas"]["StudentProgressRow"][];
        };
        ApiResponseListVideoResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["VideoResponse"][];
            errors?: components["schemas"]["FieldErrorDetail"][];
            /** Format: date-time */
            timestamp?: string;
        };
        ApiResponseListMaterialResponse: {
            success?: boolean;
            message?: string;
            data?: components["schemas"]["MaterialResponse"][];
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
    record: {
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
                "application/json": components["schemas"]["ProgressRequest"];
            };
        };
        responses: {
            /** @description OK */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseProgressResponse"];
                };
            };
            /** @description Not an active student of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseProgressResponse"];
                };
            };
        };
    };
    list: {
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
                    "application/json": components["schemas"]["ApiResponseListVideoResponse"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListVideoResponse"];
                };
            };
        };
    };
    upload: {
        parameters: {
            query?: {
                title?: string;
                lessonId?: string;
                durationSec?: number;
            };
            header?: never;
            path: {
                groupId: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "multipart/form-data": {
                    /** Format: binary */
                    file: string;
                };
                "application/json": components["schemas"]["ExternalVideoRequest"];
            };
        };
        responses: {
            /** @description Created */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseVideoResponse"];
                };
            };
            /** @description Not an https YouTube/Vimeo link */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseVideoResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseVideoResponse"];
                };
            };
        };
    };
    list_1: {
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
                    "application/json": components["schemas"]["ApiResponseListMaterialResponse"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseListMaterialResponse"];
                };
            };
        };
    };
    upload_1: {
        parameters: {
            query?: {
                title?: string;
                lessonId?: string;
            };
            header?: never;
            path: {
                groupId: string;
            };
            cookie?: never;
        };
        requestBody?: {
            content: {
                "multipart/form-data": {
                    /** Format: binary */
                    file: string;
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
                    "application/json": components["schemas"]["ApiResponseMaterialResponse"];
                };
            };
            /** @description Too large or file type not allowed */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseMaterialResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseMaterialResponse"];
                };
            };
        };
    };
    streamUrl: {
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
                    "application/json": components["schemas"]["ApiResponseStreamUrlResponse"];
                };
            };
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseStreamUrlResponse"];
                };
            };
        };
    };
    analytics: {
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
                    "application/json": components["schemas"]["ApiResponseVideoAnalyticsResponse"];
                };
            };
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ApiResponseVideoAnalyticsResponse"];
                };
            };
        };
    };
    download: {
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
            /** @description Not a member of the group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": string;
                };
            };
            /** @description No such material */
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
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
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
            /** @description Not your group */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
}
