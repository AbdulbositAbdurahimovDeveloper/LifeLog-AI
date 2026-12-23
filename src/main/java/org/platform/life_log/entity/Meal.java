package org.platform.life_log.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "meal", indexes = {
        @Index(name = "idx_meal_user_local_date_status", columnList = "user_id, local_date, status")
})
@FieldNameConstants
public class Meal extends AbsLongEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType mealType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealInputType inputType;

    // UTC
    @Column(nullable = false)
    private Instant eatenAt;

    // Foydalanuvchi vaqt zonasidagi sana
    @Column(nullable = false)
    private LocalDate localDate;

    @Column(columnDefinition = "text")
    private String note;

    // Hozirgi taomlar va savollar AI javobi shaklida (MealQuestions yozadi)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String aiRawResponse;

    @Enumerated(EnumType.STRING)
    private AiProvider provider;

    private String model;

    @Column(nullable = false)
    private int questionIndex;

    // Savollar to'plami raqami: taomlar ro'yxati yoki savollar yangilanganda oshadi (savol kaliti shundan)
    @Column(nullable = false)
    private int clarificationRound;

    // Oxirgi qo'shish yoki nom o'zgartirishdan beri javob berilgan yoki o'tkazilgan savollar soni
    @Column(nullable = false)
    private int questionsAsked;

    private Long botMessageId;

    @Column(nullable = false)
    private boolean testRun;

    // orphanRemoval bilan ro'yxatni almashtirib bo'lmaydi: faqat clear/add/remove
    @Setter(AccessLevel.NONE)
    @OneToMany(mappedBy = "meal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<MealItem> items = new ArrayList<>();

    public void addItem(MealItem item) {
        item.setMeal(this);
        items.add(item);
    }
}
