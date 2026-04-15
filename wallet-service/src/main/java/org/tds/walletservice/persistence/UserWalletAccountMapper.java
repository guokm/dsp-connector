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
                wallet_address, wallet_did, balance, status, create_time, update_time
            ) VALUES (
                #{walletUserId}, #{walletName}, #{publisherUserId}, #{publisherOrgId}, #{ownerDeptId},
                #{walletAddress}, #{walletDid}, #{balance}, #{status}, #{createTime}, #{updateTime}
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
                wallet_address = #{walletAddress},
                wallet_did = #{walletDid},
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
            """)
    int addBalance(@Param("walletUserId") String walletUserId, @Param("amount") long amount,
            @Param("updateTime") String updateTime);

    @Select("""
            SELECT id,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   balance,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM user_wallet_account
            WHERE wallet_user_id = #{walletUserId}
            ORDER BY update_time DESC, id DESC
            LIMIT 1
            """)
    UserWalletAccount findByWalletUserId(@Param("walletUserId") String walletUserId);

    @Select("""
            SELECT id,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   balance,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM user_wallet_account
            WHERE wallet_did = #{walletDid}
            ORDER BY update_time DESC, id DESC
            LIMIT 1
            """)
    UserWalletAccount findByWalletDid(@Param("walletDid") String walletDid);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM user_wallet_account
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
            </where>
            </script>
            """)
    int countRecent(@Param("walletUserId") String walletUserId);

    @Select("""
            <script>
            SELECT id,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   balance,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM user_wallet_account
            <where>
                <if test="walletUserId != null and walletUserId != ''">
                    wallet_user_id = #{walletUserId}
                </if>
            </where>
            ORDER BY update_time DESC, id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<UserWalletAccount> findRecent(@Param("walletUserId") String walletUserId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    @Select("""
            <script>
            SELECT id,
                   wallet_user_id AS walletUserId,
                   wallet_name AS walletName,
                   publisher_user_id AS publisherUserId,
                   publisher_org_id AS publisherOrgId,
                   owner_dept_id AS ownerDeptId,
                   wallet_address AS walletAddress,
                   wallet_did AS walletDid,
                   balance,
                   status,
                   create_time AS createTime,
                   update_time AS updateTime
            FROM user_wallet_account
            WHERE id IN
            <foreach item="id" collection="ids" open="(" separator="," close=")">
                #{id}
            </foreach>
            ORDER BY update_time DESC, id DESC
            </script>
            """)
    List<UserWalletAccount> findByIds(@Param("ids") List<Long> ids);
}
