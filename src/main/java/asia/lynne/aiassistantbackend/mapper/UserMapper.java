package asia.lynne.aiassistantbackend.mapper;

import asia.lynne.aiassistantbackend.entity.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper {
    User findById(Long id);
    User findByUsername(String username);
    User findByEmail(String email);
    int insert(User user);
    int update(User user);
}