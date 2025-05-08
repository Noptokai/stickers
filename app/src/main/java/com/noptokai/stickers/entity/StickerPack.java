/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.entity;

import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class StickerPack implements Parcelable, Serializable {


    @Serial
    private static final long serialVersionUID = 666001L;

    @NonNull
    private final String identifier;
    private String name;
    private String publisher;
    private String trayImageFile;
    private List<Sticker> stickers;
    private boolean animatedStickerPack;
    private boolean isWhitelisted;

    private final String publisherEmail = "";
    private final String publisherWebsite = "";
    private final String privacyPolicyWebsite = "";
    private final String licenseAgreementWebsite = "";
    private final String imageDataVersion = "1";
    private final boolean avoidCache = false;
    private final String iosAppStoreLink = "";
    private final String androidPlayStoreLink = "";


    public StickerPack(
            @NonNull final String identifier,
            @NonNull String name,
            @NonNull String publisher,
            @NonNull String trayImageFile,
            @NonNull List<Sticker> stickers,
            boolean animatedStickerPack) {
        this.identifier = identifier;
        this.name = name;
        this.publisher = publisher;
        this.trayImageFile = trayImageFile;
        this.stickers = stickers;
        this.animatedStickerPack = animatedStickerPack;
    }

    public StickerPack(Parcel in) {
        identifier = readId(in);
        name = in.readString();
        publisher = in.readString();
        trayImageFile = in.readString();
        stickers = in.createTypedArrayList(Sticker.CREATOR);
        animatedStickerPack = in.readByte() != 0;
        isWhitelisted = in.readByte() != 0;
    }

    public static final Creator<StickerPack> CREATOR = new Creator<>() {
        @Override
        public StickerPack createFromParcel(@NonNull Parcel in) {
            return new StickerPack(in);
        }

        @Override
        public StickerPack[] newArray(int size) {
            return new StickerPack[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(identifier);
        dest.writeString(name);
        dest.writeString(publisher);
        dest.writeString(trayImageFile);
        dest.writeTypedList(stickers);
        dest.writeByte((byte) (animatedStickerPack ? 1 : 0));
        dest.writeByte((byte) (isWhitelisted ? 1 : 0));
    }

    private String readId(@NonNull Parcel in) {
        final String id = in.readString();
        if (TextUtils.isEmpty(id)) {
            throw new IllegalStateException("id can not be null");
        }
        return id;
    }
}
