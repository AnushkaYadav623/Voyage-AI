"""Service module for budget optimization, expense line item adjustments, and member affordability."""

from datetime import datetime, timezone
from decimal import Decimal
import logging

from app.prompts.budget_prompts import (
    BUDGET_SYSTEM_INSTRUCTION,
    build_budget_prompt,
)
from app.schemas.budget import (
    BudgetOptimizationRequest,
    BudgetOptimizationResponse,
    ExpenseCategory,
    GeminiBudgetOptimization,
    MemberBudgetAnalysis,
    OptimizationSuggestion,
    OptimizedBudget,
)
from app.services.gemini_service import GeminiService
from app.utils.calculations import (
    calculate_budget_difference,
    calculate_budget_status,
    calculate_per_person_cost,
    calculate_savings,
    calculate_total_cost,
)

logger = logging.getLogger("tripsync-ai.budget-service")

BUDGET_DISCLAIMER = (
    "Cost optimization suggestions and projected savings are advisory estimates based on market benchmarks. "
    "Actual rates must be verified directly with airlines, hotels, and tour operators prior to booking."
)


class BudgetService:
    """Coordinates AI budget optimization, deterministic financial recalculation, and member affordability checks."""

    def __init__(self, gemini_service: GeminiService) -> None:
        """Initialize with Gemini client service.

        Args:
            gemini_service: Injected Gemini AI service.
        """
        self.gemini_service = gemini_service

    def optimize(
        self, request: BudgetOptimizationRequest, request_id: str
    ) -> BudgetOptimizationResponse:
        """Optimize trip expenses against group and individual member budget constraints.

        Args:
            request: Validated budget optimization request payload.
            request_id: Unique request correlation ID.

        Returns:
            BudgetOptimizationResponse with recalculated savings and affordability metrics.
        """
        logger.info(
            "Optimizing budget for trip_id=%s, target_budget=%s %s (request_id=%s)",
            request.trip_id,
            request.total_budget,
            request.currency,
            request_id,
        )

        # 1. Deterministic calculation: Original Total
        original_costs = [e.estimated_cost for e in request.expenses]
        original_total = calculate_total_cost(original_costs)

        # 2. Call Gemini for strategic savings proposals
        prompt = build_budget_prompt(request)
        gemini_result: GeminiBudgetOptimization = self.gemini_service.generate_structured(
            prompt=prompt,
            response_schema=GeminiBudgetOptimization,
            system_instruction=BUDGET_SYSTEM_INSTRUCTION,
        )

        # 3. Deterministically recalculate savings for each suggestion
        processed_suggestions: list[OptimizationSuggestion] = []
        suggested_costs_by_category: dict[str, float] = {}

        for s in gemini_result.suggestions:
            savings = calculate_savings(
                original=s.current_cost,
                optimized=s.suggested_cost,
            )
            processed_suggestions.append(
                OptimizationSuggestion(
                    category=s.category,
                    current_cost=s.current_cost,
                    suggested_cost=s.suggested_cost,
                    savings=savings,
                    suggestion=s.suggestion,
                    description=s.description,
                    trade_off=s.trade_off,
                    impact=s.impact,
                )
            )
            suggested_costs_by_category[s.category.lower().strip()] = s.suggested_cost

        # 4. Deterministically compile updated expense breakdown and total
        updated_breakdown: list[ExpenseCategory] = []
        for exp in request.expenses:
            cat_key = exp.category.lower().strip()
            if cat_key in suggested_costs_by_category:
                opt_cost = suggested_costs_by_category[cat_key]
                updated_breakdown.append(
                    ExpenseCategory(
                        category=exp.category,
                        estimated_cost=opt_cost,
                        notes=f"Optimized from {exp.estimated_cost:,.2f} {request.currency}",
                    )
                )
            else:
                updated_breakdown.append(exp)

        optimized_total = calculate_total_cost([e.estimated_cost for e in updated_breakdown])
        total_savings = calculate_savings(original_total, optimized_total)

        # 5. Compute per-person metrics
        per_person_original = calculate_per_person_cost(original_total, request.group_size)
        per_person_optimized = calculate_per_person_cost(optimized_total, request.group_size)
        per_person_savings = calculate_per_person_cost(total_savings, request.group_size)

        # Overall group budget status
        min_group_target = sum(m.min_budget for m in request.member_budgets)
        group_budget_status = calculate_budget_status(
            total=optimized_total,
            min_budget=min_group_target if min_group_target > 0 else 0.0,
            max_budget=request.total_budget,
        )

        optimized_budget_obj = OptimizedBudget(
            original_total=original_total,
            optimized_total=optimized_total,
            total_savings=total_savings,
            per_person_original=per_person_original,
            per_person_optimized=per_person_optimized,
            per_person_savings=per_person_savings,
            budget_status=group_budget_status,
            suggestions=processed_suggestions,
            expense_breakdown=updated_breakdown,
        )

        # 6. Deterministically evaluate each member's budget affordability
        member_analyses: list[MemberBudgetAnalysis] = []
        for m in request.member_budgets:
            member_status = calculate_budget_status(
                total=per_person_optimized,
                min_budget=m.min_budget,
                max_budget=m.max_budget,
            )
            diff = calculate_budget_difference(
                total=per_person_optimized,
                max_budget=m.max_budget,
            )
            member_analyses.append(
                MemberBudgetAnalysis(
                    member_id=m.member_id,
                    min_budget=m.min_budget,
                    max_budget=m.max_budget,
                    per_person_cost=per_person_optimized,
                    status=member_status,
                    difference=diff,
                )
            )

        now_iso = datetime.now(timezone.utc).isoformat()

        return BudgetOptimizationResponse(
            request_id=request_id,
            trip_id=request.trip_id,
            optimization=optimized_budget_obj,
            member_budget_analysis=member_analyses,
            recommendations=gemini_result.recommendations,
            disclaimer=BUDGET_DISCLAIMER,
            assumptions=gemini_result.assumptions,
            generated_at=now_iso,
        )
