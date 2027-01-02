package com.group4.ecommerceplatform.services.client;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.group4.ecommerceplatform.repositories.UserRepository;
import java.util.List;

@Service
public class AddressBook {
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    public AddressBook(JdbcTemplate jdbc, UserRepository users) { this.jdbc=jdbc; this.users=users; }
    public record Entry(int id, String label, String phone, String address, boolean isDefault) {}
    public List<Entry> list(Integer user) {
        return jdbc.query("select id,label,phone,address,is_default from addresses where user_id=? order by is_default desc,id",
                (rs,n)->new Entry(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getBoolean(5)),user);
    }
    @Transactional
    public void save(Integer user, Integer id, String label, String phone, String address) {
        users.findByIdForUpdate(user).orElseThrow();
        if (label==null || label.isBlank() || label.length()>80 || phone==null ||
                !phone.matches("[+0-9() .-]{8,20}") || phone.chars().filter(Character::isDigit).count()<8 ||
                address==null || address.trim().length()<10 || address.length()>500)
            throw new IllegalArgumentException("Tên, số điện thoại hoặc địa chỉ không hợp lệ");
        if (id==null) {
            if (list(user).size()>=20) throw new IllegalArgumentException("Tối đa 20 địa chỉ");
            jdbc.update("insert into addresses(user_id,label,phone,address) values(?,?,?,?)",user,label.trim(),phone.trim(),address.trim());
        } else if (jdbc.update("update addresses set label=?,phone=?,address=? where id=? and user_id=?",label.trim(),phone.trim(),address.trim(),id,user)!=1)
            throw new IllegalArgumentException("Không tìm thấy địa chỉ");
    }
    @Transactional
    public void setDefault(Integer user,int id){
        users.findByIdForUpdate(user).orElseThrow();
        if(list(user).stream().noneMatch(a->a.id()==id))throw new IllegalArgumentException("Không tìm thấy địa chỉ");
        jdbc.update("update addresses set is_default=FALSE where user_id=?",user);
        jdbc.update("update addresses set is_default=TRUE where user_id=? and id=?",user,id);
    }
    @Transactional
    public void delete(Integer user, int id) {
        users.findByIdForUpdate(user).orElseThrow();
        if (jdbc.update("delete from addresses where user_id=? and id=?",user,id)!=1)
            throw new IllegalArgumentException("Không tìm thấy địa chỉ");
    }
}
