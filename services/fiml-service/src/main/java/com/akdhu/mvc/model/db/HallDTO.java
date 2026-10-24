package com.akdhu.mvc.model.db;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * @TableName hall
 */
@TableName(value ="hall")
@Data
public class HallDTO {
    private Integer id;

    private String name;

    private Object seatLayout;

    private Integer totalSeats;

    private Integer isDeleted;

    @Override
    public boolean equals(Object that) {
        if (this == that) {
            return true;
        }
        if (that == null) {
            return false;
        }
        if (getClass() != that.getClass()) {
            return false;
        }
        HallDTO other = (HallDTO) that;
        return (this.getId() == null ? other.getId() == null : this.getId().equals(other.getId()))
            && (this.getName() == null ? other.getName() == null : this.getName().equals(other.getName()))
            && (this.getSeatLayout() == null ? other.getSeatLayout() == null : this.getSeatLayout().equals(other.getSeatLayout()))
            && (this.getTotalSeats() == null ? other.getTotalSeats() == null : this.getTotalSeats().equals(other.getTotalSeats()))
            && (this.getIsDeleted() == null ? other.getIsDeleted() == null : this.getIsDeleted().equals(other.getIsDeleted()));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((getId() == null) ? 0 : getId().hashCode());
        result = prime * result + ((getName() == null) ? 0 : getName().hashCode());
        result = prime * result + ((getSeatLayout() == null) ? 0 : getSeatLayout().hashCode());
        result = prime * result + ((getTotalSeats() == null) ? 0 : getTotalSeats().hashCode());
        result = prime * result + ((getIsDeleted() == null) ? 0 : getIsDeleted().hashCode());
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getSimpleName());
        sb.append(" [");
        sb.append("Hash = ").append(hashCode());
        sb.append(", id=").append(id);
        sb.append(", name=").append(name);
        sb.append(", seatLayout=").append(seatLayout);
        sb.append(", totalSeats=").append(totalSeats);
        sb.append(", isDeleted=").append(isDeleted);
        sb.append("]");
        return sb.toString();
    }
}