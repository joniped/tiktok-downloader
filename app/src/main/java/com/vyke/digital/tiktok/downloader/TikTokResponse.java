package com.vyke.digital.tiktok.downloader;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class TikTokResponse {
    @SerializedName("status")
    public String status;

    @SerializedName("message")
    public String message;

    @SerializedName("data")
    public VideoData data;

    public static class VideoData {
        @SerializedName("id")
        public String id;

        @SerializedName("type")
        public String type; // "video" or "images"

        @SerializedName("desc")
        public String desc;

        @SerializedName("thumbnail")
        public String thumbnail;

        @SerializedName("author")
        public Author author;

        @SerializedName("statistics")
        public Statistics statistics;

        @SerializedName("duration")
        public int duration;

        @SerializedName("region")
        public String region;

        @SerializedName("video")
        public VideoStreams video;

        @SerializedName("images")
        public List<ImageItem> images;

        @SerializedName("music")
        public MusicData music;
    }

    public static class Author {
        @SerializedName("name")
        public String name;

        @SerializedName("username")
        public String username;

        @SerializedName("avatar")
        public String avatar;

        @SerializedName("verified")
        public boolean verified;
    }

    public static class VideoStreams {
        @SerializedName("hd")
        public String hd;

        @SerializedName("noWatermark")
        public List<QualityItem> noWatermark;

        @SerializedName("withWatermark")
        public List<QualityItem> withWatermark;
    }

    public static class QualityItem {
        @SerializedName("url")
        public String url;

        @SerializedName("quality")
        public String quality;

        @SerializedName("size")
        public String size;

        @SerializedName("sizeBytes")
        public long sizeBytes;
    }

    public static class ImageItem {
        @SerializedName("url")
        public String url;

        @SerializedName("width")
        public int width;

        @SerializedName("height")
        public int height;
    }

    public static class MusicData {
        @SerializedName("title")
        public String title;

        @SerializedName("author")
        public String author;

        @SerializedName("cover")
        public String cover;

        @SerializedName("url")
        public String url;

        @SerializedName("duration")
        public int duration;
    }

    public static class Statistics {
        @SerializedName("likes")
        public String likes;

        @SerializedName("comments")
        public String comments;

        @SerializedName("shares")
        public String shares;

        @SerializedName("views")
        public String views;
    }
}
