import com.akdhu.social.SocialServiceApplication;
import com.akdhu.social.model.PageCommentDTO;
import com.akdhu.social.service.FilmComment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = SocialServiceApplication.class)
public class CommentTest {
    @Autowired
    FilmComment filmComment;

    @Test
    public void getComment(){
        PageCommentDTO comment = filmComment.getComment(2099719737533726721L, 2);
        if (comment.getRecords().isEmpty()) {
            System.out.println("没有查出数据");
        }
        System.out.println(comment.getRecords().toString());
    }
}
