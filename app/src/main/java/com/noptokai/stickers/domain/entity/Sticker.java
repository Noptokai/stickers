/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.domain.entity;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import lombok.Data;


@Data
@Entity
public class Sticker {


    @PrimaryKey(autoGenerate = true)
    private long id;
    private String imageFileName;
    private long stickerPackId;

    public Sticker (long id, @NonNull String imageFileName, long stickerPackId){
        this.id = id;
        this.imageFileName = imageFileName;
        this.stickerPackId = stickerPackId;
    }

}
