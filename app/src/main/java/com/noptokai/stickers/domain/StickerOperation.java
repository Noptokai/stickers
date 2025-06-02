package com.noptokai.stickers.domain;

import lombok.Getter;


@Getter
public enum StickerOperation {


    REMOVE(0), ADD(1);

    private final int code;

    StickerOperation(int code) {
        this.code = code;
    }

}
