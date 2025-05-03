package com.noptokai.stickers.entity;


public class StickerPackException extends Exception {


    public StickerPackException(String msg){
        super(msg);
    }

    public StickerPackException(String msg, Throwable cause){
        super(msg, cause);
    }

    public StickerPackException(Throwable cause){
        super(cause);
    }

}
