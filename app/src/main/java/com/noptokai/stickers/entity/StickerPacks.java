package com.noptokai.stickers.entity;

import com.noptokai.stickers.wa.StickerPack;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;

import lombok.Data;

@Data
public class StickerPacks implements Serializable {

    @Serial
    private static final long serialVersionUID = 666000L;


    private ArrayList<StickerPack> stickerPackList;

    public StickerPacks(final ArrayList<StickerPack> stickerPackList){
        this.setStickerPackList(stickerPackList);
    }

}
