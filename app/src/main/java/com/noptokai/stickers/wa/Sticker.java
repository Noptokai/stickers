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
import java.util.Collections;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Sticker implements Parcelable, Serializable {


    @Serial
    private static final long serialVersionUID = 666002L;


    String imageFileName;
    final List<String> emojis = Collections.singletonList("");
    final String accessibilityText = "";
    long size;

    public Sticker(String imageFileName) {
        this.imageFileName = imageFileName;
    }

    private Sticker(Parcel in) {
        imageFileName = in.readString();
        size = in.readLong();
    }

    public static final Creator<Sticker> CREATOR = new Creator<Sticker>() {
        @Override
        public Sticker createFromParcel(Parcel in) {
            return new Sticker(in);
        }

        @Override
        public Sticker[] newArray(int size) {
            return new Sticker[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(imageFileName);
        dest.writeLong(size);
    }
}
