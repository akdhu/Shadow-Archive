
import com.akdhu.mvc.FilmServiceApplication;
import jakarta.annotation.Resource;
import org.codelibs.jcifs.smb.impl.SmbFile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.integration.smb.session.SmbSession;
import org.springframework.integration.smb.session.SmbSessionFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = FilmServiceApplication.class)
class SmbTest {

    @Resource
    private SmbSessionFactory smbSessionFactory;

    @Test
    void testSmbConnection() throws IOException {
        System.out.println("=== SMB 连接测试 ===");
        System.out.println("Factory 配置: host=" + smbSessionFactory.getHost()
                + ", port=" + smbSessionFactory.getPort()
                + ", domain=" + smbSessionFactory.getDomain()
                + ", username=" + smbSessionFactory.getUsername()
                + ", shareAndDir=" + smbSessionFactory.getShareAndDir());

        // 1. 创建 session
        SmbSession session = smbSessionFactory.getSession();
        assertNotNull(session, "❌ Session 创建失败，认证可能没通过");
        System.out.println("✅ Session 创建成功");

        // 2. 列出共享目录内容（这步能成功说明真正连上了）
        SmbFile[] list = session.list("");
        List<SmbFile> files = Arrays.stream(list).toList();
        if (files != null) {
            for (SmbFile f : files) {
                System.out.println(f.getName());
                System.out.println("   - " + f);
            }
        }

    }

}