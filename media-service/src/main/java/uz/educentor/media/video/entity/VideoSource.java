package uz.educentor.media.video.entity;

public enum VideoSource {
    /** File uploaded to MinIO, played through a signed link. */
    UPLOAD,
    /** YouTube or Vimeo link. */
    EXTERNAL_URL
}
