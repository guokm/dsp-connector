package org.tds.walletservice.persistence;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.tds.walletservice.domain.UserWalletAccount;

import java.util.List;

@Mapper
public interface UserWalletAccountMapper {
    @Insert("""
            INSERT INTO user_wallet_account (
                wallet_user_id, wallet_name, publisher_user_id, publisher_org_id, owner_dept_id,
                connector_id, connector_name, wallet_address, wallet_did, settlement_ratio_bps,
                balance, status, create_time, update_time
            ) VALUES (
                #{walletUserId}, #{walletName}, #{publisherUserId}, #{publisherOrgId}, #{ownerDeptId},
                #{connectorId}, #{connectorName}, #{walletAddress}, #{walletDid}, #{settlementRatioBps},
                #{balance}, #{status}, #{createTime}, #{updateTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(UserWalletAccount record);

    @Update("""
            UPDATE user_wallet_account
            SET wallet_user_id = #{walletUserId},
                wallet_name = #{walletName},
                publisher_user_id = #{publisherUserId},
                publisher_org_id = #{publisherOrgId},
                owner_dept_id = #{ownerDeptId},
                connector_id = #{connectorId},
                connector_name = #{connectorName},
                wallet_address = #{walletAddress},
                wallet_did = #{walletDid},
                settlement_ratio_bps = #{settlementRatioBps},
                balance = #{balance},
                status = #{status},
                update_time = #{updateTime}
            WHERE id = #{id}
            """)
    int updateById(UserWalletAccount record);

    @Update("""
            UPDATE user_wallet_account
            SET balance = balance + #{amount},
                update_time = #{updateTime}
            WHERE wallet_user_id = #{walletUserId}
              AND connector_id = #{connectorId}
            """)
    int addBalance(@Param("walletUserId") String walletUserId, @Param("connectorId") String connectorId,
            @Param("amount") long amount, @Param("updateTime") String updateTime);

    @Select("""
            SELECT id,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   settlement_ratio_bps AS settlementRatioBps,
                   balance,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM user_wallet_account
            WHERE wallet_user_id = #{walletUserId}
              AND connector_id = #{connectorId}
            LIMIT 1
            """)
    UserWalletAccount findByWalletUserAndConnector(@Param("walletUserId") String walletUserId,
            @Param("connectorId") String connectorId);

    @Select("""
            <script>
            SELECT id,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   connector_id AS connectorId,
                   connector_name AS connectorName,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   settlement_ratio_bps AS settlementRatioBps,
                   balance,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM user_wallet_account
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
                <if test="connectorId != null and connectorId != ''">
                    <if test="walletUserId != null and walletUserId != ''">AND</if>
                    connector_id = #{connectorId}
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT ${limit}
            </script>
            """)
    List<UserWalletAccount> findRecent(@Param("walletUserId") String walletUserId,
            @Param("connectorId") String connectorId, @Param("limit") int limit);
}
