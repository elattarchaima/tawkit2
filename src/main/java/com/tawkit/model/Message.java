package com.tawkit.model;

public class Message {

    private int id;
    private MessageType type;
    private String text;
    private String source;     // ex : référence du verset ou du hadith
    private boolean active;

    public Message() {
    }

    public Message(MessageType type, String text, String source, boolean active) {
        this.type = type;
        this.text = text;
        this.source = source;
        this.active = active;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public MessageType getType() { return type; }
    public void setType(MessageType type) { this.type = type; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return "Message [id=" + id + ", type=" + type + ", text=" + text
                + ", source=" + source + ", active=" + active + "]";
    }
}
