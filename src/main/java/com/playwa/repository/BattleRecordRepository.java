package com.playwa.repository;

import com.playwa.model.BattleRecord;
import com.playwa.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BattleRecordRepository extends JpaRepository<BattleRecord, Long> {
    List<BattleRecord> findTop30ByPlayerOrderByPlayedAtDescIdDesc(Player player);
    int deleteByPlayer(Player player);
}
