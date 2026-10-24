import com.akdhu.mvc.FilmServiceApplication;
import com.akdhu.mvc.model.es.ESSearchResultDTO;
import com.akdhu.mvc.service.movielist.search.paging.ESSearchPaging;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;

@SpringBootTest(classes = FilmServiceApplication.class)
public class TestPaging {
    @Test
    public void testESPaging(){
        ESSearchPaging searchPaging = new ESSearchPaging();
        try {
            Page<ESSearchResultDTO> dtos = searchPaging.doSearchWithPage("查询", "ESNullSearchtest:", 0, 10, 0, ESSearchResultDTO.class, null);
            for (ESSearchResultDTO resultDTO : dtos.getContent()) {
                System.out.println(resultDTO.toString());
            }
        } catch (Exception e) {
            System.out.println("没有查询到数据");
            throw new RuntimeException(e);
        }

    }
}
