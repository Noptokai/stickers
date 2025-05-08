package com.noptokai.stickers.entity;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;

import lombok.Data;


@Data
public class StickerPacks implements Serializable {


    @Serial
    private static final long serialVersionUID = 666000L;

    private ArrayList<StickerPack> stickerPackList;


    public StickerPacks() {
        stickerPackList = new ArrayList<>();
    }

}
