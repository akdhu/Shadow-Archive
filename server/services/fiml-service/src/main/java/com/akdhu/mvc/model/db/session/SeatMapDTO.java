package com.akdhu.mvc.model.db.session;

import lombok.Data;

import java.util.List;

@Data
public class SeatMapDTO {
    private String name;
    private List<SeatsDTO> seats;
}
