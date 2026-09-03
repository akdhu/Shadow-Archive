package com.akdhu.auth.model.clientdto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class ClientUserDTO {
    private long userId;
    private String userName;
    private String password;
    private String phone;
    private Integer role;

}
