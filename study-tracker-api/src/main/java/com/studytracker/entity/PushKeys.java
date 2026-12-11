package com.studytracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Par de chaves VAPID do servidor (linha unica, id = 1). */
@Entity
@Table(name = "push_keys")
@Getter
@Setter
@NoArgsConstructor
public class PushKeys {

    public static final int SINGLETON_ID = 1;

    @Id
    private Integer id;

    @Column(name = "public_key", nullable = false, length = 200)
    private String publicKey;

    @Column(name = "private_key", nullable = false, length = 200)
    private String privateKey;
}
