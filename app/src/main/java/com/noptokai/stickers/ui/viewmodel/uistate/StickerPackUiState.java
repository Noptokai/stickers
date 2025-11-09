package com.noptokai.stickers.ui.viewmodel.uistate;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;


@Data
public class StickerPackUiState implements Parcelable {


    public static final Creator<StickerPackUiState> CREATOR = new Creator<>() {
        @Override
        public StickerPackUiState createFromParcel(@NonNull Parcel in) {
            return new StickerPackUiState(in);
        }

        @Override
        public StickerPackUiState[] newArray(int size) {
            return new StickerPackUiState[size];
        }
    };

    private String identifier;
    private String name;
    private String publisher;
    private TrayImageUiState trayImage;
    private ArrayList<StickerUiState> stickers = new ArrayList<>();
    private boolean isAnimatedStickerPack;
    private boolean isWhitelisted;

    private Throwable error;

    private final String publisherEmail = "";
    private final String publisherWebsite = "";
    private final String privacyPolicyWebsite = "";
    private final String licenseAgreementWebsite = "";
    private final String imageDataVersion = "1";
    private final boolean avoidCache = false;
    private final String iosAppStoreLink = "";
    private final String androidPlayStoreLink = "";


    public StickerPackUiState() {
        this.identifier = null;
    }

    public StickerPackUiState(
            @NonNull String identifier,
            @NonNull String name,
            @NonNull String publisher,
            @NonNull TrayImageUiState trayImage,
            @NonNull List<StickerUiState> stickers,
            boolean isAnimatedStickerPack,
            boolean isWhitelisted) {
        this.identifier = identifier;
        this.name = name;
        this.publisher = publisher;
        this.trayImage = trayImage;
        this.stickers.addAll(stickers);
        this.isAnimatedStickerPack = isAnimatedStickerPack;
        this.isWhitelisted = isWhitelisted;
    }

    public StickerPackUiState(Parcel in) {
        identifier = in.readString();
        name = in.readString();
        publisher = in.readString();
        trayImage = in.readTypedObject(TrayImageUiState.CREATOR);
        in.readTypedList(stickers, StickerUiState.CREATOR);
        isAnimatedStickerPack = in.readByte() != 0;
        isWhitelisted = in.readByte() != 0;
    }

    public StickerPackUiState(Throwable e) {
        this.error = e;
    }

    public void addSticker(@NonNull StickerUiState sticker) {
        stickers.add(sticker);
    }

    public void addStickers(@NonNull List<StickerUiState> stickerList) {
        stickers.addAll(stickerList);
    }

    public void removeStickers(@NonNull List<StickerUiState> stickers) {
        getStickers().removeAll(stickers);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(identifier);
        dest.writeString(name);
        dest.writeString(publisher);
        dest.writeTypedObject(trayImage, flags);
        dest.writeTypedList(stickers);
        dest.writeByte((byte) (isAnimatedStickerPack ? 1 : 0));
        dest.writeByte((byte) (isWhitelisted ? 1 : 0));
    }

}