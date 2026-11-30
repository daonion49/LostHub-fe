package losthub.model;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 게시글 등록·수정 화면에서 서버로 보낼 값. */
public class PostForm {
    public PostType type;
    public String title;
    public Category category;                         // null = 미지정
    public String place;                              // null = 미지정
    public LocalDate eventDate;
    public String features = "";
    public String description = "";
    public List<String> keptImageUrls = new ArrayList<>(); // 수정할 때 그대로 둘 기존 사진
    public List<File> newImages = new ArrayList<>();       // 새로 올릴 사진 파일
}
