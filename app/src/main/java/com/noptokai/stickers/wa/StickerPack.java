/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.noptokai.stickers.wa;

import android.os.Parcel;
import android.os.Parcelable;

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


    String identifier;
    String name;
    String publisher;
    String trayImageFile;
    boolean animatedStickerPack;
    List<Sticker> stickers;
    boolean isWhitelisted;

    final String publisherEmail = "";
    final String publisherWebsite = "";
    final String privacyPolicyWebsite = "";
    final String licenseAgreementWebsite = "";
    final String imageDataVersion = "1";
    final boolean avoidCache = false;
    final String iosAppStoreLink = "";
    final String androidPlayStoreLink= "";

    public StickerPack(String identifier, String name, String publisher, String trayImageFile, boolean animatedStickerPack) {
        this.identifier = identifier;
        this.name = name;
        this.publisher = publisher;
        this.trayImageFile = trayImageFile;
        this.animatedStickerPack = animatedStickerPack;
    }

    private StickerPack(Parcel in) {
        identifier = in.readString();
        name = in.readString();
        publisher = in.readString();
        trayImageFile = in.readString();
        stickers = in.createTypedArrayList(Sticker.CREATOR);
        isWhitelisted = in.readByte() != 0;
        animatedStickerPack = in.readByte() != 0;
    }

    public static final Creator<StickerPack> CREATOR = new Creator<StickerPack>() {
        @Override
        public StickerPack createFromParcel(Parcel in) {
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
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(identifier);
        dest.writeString(name);
        dest.writeString(publisher);
        dest.writeString(trayImageFile);
        dest.writeTypedList(stickers);
        dest.writeByte((byte) (isWhitelisted ? 1 : 0));
        dest.writeByte((byte) (animatedStickerPack ? 1 : 0));
    }
}
