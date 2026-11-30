"""Schemas for budget optimization, expense breakdowns, and per-member affordability analysis."""

from pydantic import BaseModel, Field, model_validator


# ============================================================================
# Request Models
# ============================================================================

class ExpenseCategory(BaseModel):
    """Estimated expense for a specific category."""

    category: str = Field(..., description="Expense category (e.g. accommodation, flights, dining, activities)")
    estimated_cost: float = Field(..., ge=0, description="Estimated total cost in specified currency")
    notes: str | None = Field(default=None, description="Notes, vendor estimates, or details")


class MemberBudget(BaseModel):
    """Budget constraints for an individual traveler."""

    member_id: str = Field(..., description="Unique member identifier")
    min_budget: float = Field(..., ge=0, description="Minimum willing spend")
    max_budget: float = Field(..., ge=0, description="Maximum ceiling budget")

    @model_validator(mode="after")
    def validate_budget_bounds(self) -> "MemberBudget":
        """Verify min_budget <= max_budget."""
        if self.min_budget > self.max_budget:
            raise ValueError(
                f"min_budget ({self.min_budget}) cannot exceed max_budget ({self.max_budget})"
            )
        return self


class BudgetOptimizationRequest(BaseModel):
    """Request payload for optimizing trip expenses against group budget limits."""

    trip_id: str = Field(..., description="Unique trip identifier")
    group_size: int = Field(..., ge=1, le=50, description="Total number of travelers")
    currency: str = Field(default="USD", description="3-letter currency code")
    trip_duration_days: int = Field(..., ge=1, le=30, description="Length of trip in days")
    destination: str = Field(..., min_length=1, description="Trip destination")
    total_budget: float = Field(..., ge=0, description="Target total group budget")
    member_budgets: list[MemberBudget] = Field(
        ..., min_length=1, description="Individual budget ceilings for each member"
    )
    expenses: list[ExpenseCategory] = Field(
        ..., min_length=1, description="Current estimated expense line items"
    )
    accommodation_type: str | None = Field(
        default=None, description="Selected accommodation style or tier"
    )
    transport_type: str | None = Field(
        default=None, description="Selected transportation mode"
    )
    priorities: list[str] = Field(
        default_factory=list, description="Priorities where the group prefers not to cut costs"
    )


# ============================================================================
# Gemini Structured Output Schemas
# ============================================================================

class GeminiOptimizationSuggestion(BaseModel):
    """Optimization proposal for a specific expense line item from Gemini."""

    category: str = Field(..., description="Targeted expense category")
    current_cost: float = Field(..., description="Current projected cost")
    suggested_cost: float = Field(..., description="Suggested reduced cost")
    suggestion: str = Field(..., description="Summary action to achieve savings")
    description: str = Field(..., description="Detailed explanation of the saving strategy")
    trade_off: str = Field(..., description="Trade-off or convenience impact of this change")
    impact: str = Field(..., description="Impact severity: low, medium, or high")


class GeminiBudgetOptimization(BaseModel):
    """Root Gemini structured response for budget optimization."""

    suggestions: list[GeminiOptimizationSuggestion] = Field(
        ..., description="Line-by-line optimization suggestions"
    )
    recommendations: list[str] = Field(
        ..., description="Broad spending strategies and group saving tips"
    )
    member_budget_analysis: list[str] = Field(
        ..., description="Qualitative analysis of how well the budget fits individual member ranges"
    )
    assumptions: list[str] = Field(
        ..., description="Underlying pricing and seasonal assumptions"
    )


# ============================================================================
# API Response Models
# ============================================================================

class OptimizationSuggestion(BaseModel):
    """Concrete cost-saving recommendation with computed savings."""

    category: str
    current_cost: float
    suggested_cost: float
    savings: float
    suggestion: str
    description: str
    trade_off: str
    impact: str


class MemberBudgetAnalysis(BaseModel):
    """Affordability status evaluated for an individual member."""

    member_id: str
    min_budget: float
    max_budget: float
    per_person_cost: float
    status: str  # within_budget, over_budget, under_budget
    difference: float


class OptimizedBudget(BaseModel):
    """Group-level budget comparison before and after optimization."""

    original_total: float
    optimized_total: float
    total_savings: float
    per_person_original: float
    per_person_optimized: float
    per_person_savings: float
    budget_status: str
    suggestions: list[OptimizationSuggestion]
    expense_breakdown: list[ExpenseCategory]


class BudgetOptimizationResponse(BaseModel):
    """Top-level API response for budget optimization."""

    request_id: str
    trip_id: str
    optimization: OptimizedBudget
    member_budget_analysis: list[MemberBudgetAnalysis]
    recommendations: list[str]
    disclaimer: str
    assumptions: list[str]
    generated_at: str
