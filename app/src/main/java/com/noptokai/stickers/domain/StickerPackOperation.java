package com.noptokai.stickers.domain;

import lombok.Getter;


@Getter
public enum StickerPackOperation {


    REMOVE(-1), CHANGE(0), ADD(1);

    private final int code;

    StickerPackOperation(int code) {
        this.code = code;
    }

    public static StickerPackOperation fromCode(int code) {
        for (StickerPackOperation op : StickerPackOperation.values()) {
            if (op.code == code) {
                return op;
            }
        }
        throw new UnsupportedOperationException("invalid operation code: " + code);
    }
}
