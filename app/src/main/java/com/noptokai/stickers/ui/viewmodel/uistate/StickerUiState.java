package com.noptokai.stickers.ui.viewmodel.uistate;

import android.net.Uri;
import android.os.Parcel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import lombok.Data;
import lombok.EqualsAndHashCode;


@Data
@EqualsAndHashCode(callSuper = true)
public class StickerUiState extends ImageUiState {


    public static final Creator<StickerUiState> CREATOR = new Creator<>() {
        @Override
        public StickerUiState createFromParcel(@NonNull Parcel in) {
            return new StickerUiState(in);
        }

        @Override
        public StickerUiState[] newArray(int size) {
            return new StickerUiState[size];
        }
    };

    private long id;
    private final List<String> emojis = Arrays.asList("😆", "🤣", "😂");
    private final String accessibilityText = "";
    private long size;


    public StickerUiState() {
        super();
    }


    public StickerUiState(long id, @NonNull String fileName, @Nullable Uri uri) {
        super(fileName, uri);
        this.id = id;
    }

    public StickerUiState(long id, @NonNull String fileName, @Nullable Uri uri, byte[] content) {
        super(fileName, uri, content);
        this.id = id;
    }

    public StickerUiState(long id, @NonNull String fileName, @Nullable Uri uri, byte[] content, boolean temp) {
        super(fileName, uri, content, temp);
        this.id = id;
    }

    private StickerUiState(Parcel in) {
        super(Objects.requireNonNull(in.readString()), in.readTypedObject(Uri.CREATOR));
        id = in.readLong();
        size = in.readLong();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeString(getFileName());
        dest.writeTypedObject(getUri(), flags);
        dest.writeLong(id);
        dest.writeLong(size);
    }
}
