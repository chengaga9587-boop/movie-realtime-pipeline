package com.bili.flink.model;

/**
 * 评论实体类
 * 对应 Kafka bili_comment topic 里的 JSON
 */
public class Comment {

    public long rpid;
    public long videoId;
    public long userId;
    public String userName;
    public String content;
    public int likeCount;
    public long ctime;
    public int rcount;
    public long ts;

    // 无参构造（Jackson 反序列化需要）
    public Comment() {
    }

    @Override
    public String toString() {
        return "Comment{" +
                "rpid=" + rpid +
                ", videoId=" + videoId +
                ", userName='" + userName + '\'' +
                ", content='" + content + '\'' +
                '}';
    }
}