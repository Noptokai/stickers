package com.noptokai.stickers.domain.entity;

import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.List;

import lombok.Data;


@Data
public class StickerPackWithStickers {


    @Embedded
    StickerPack stickerPack;
    @Relation(entityColumn = "stickerPackId", parentColumn = "id")
    List<Sticker> stickers;


    public StickerPackWithStickers() {
    }


    public StickerPackWithStickers(StickerPack stickerPack, List<Sticker> stickers) {
        this.stickerPack = stickerPack;
        this.stickers = stickers;
    }
}
