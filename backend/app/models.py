"""Garment contract shared between the wardrobe and the live compositor."""

from enum import Enum

from pydantic import BaseModel, Field


class Category(str, Enum):
    TOPS = "tops"
    BOTTOMS = "bottoms"
    OUTERWEAR = "outerwear"
    DRESSES = "dresses"
    OTHER = "other"
    UNCATEGORIZED = "uncategorized"


class Point(BaseModel):
    """Normalized to the garment texture's own pixel bounds, origin top-left."""

    x: float = Field(ge=0.0, le=1.0)
    y: float = Field(ge=0.0, le=1.0)


class GarmentAnchors(BaseModel):
    """Six control points for the thin-plate-spline warp."""

    shoulder_left: Point
    shoulder_right: Point
    waist_left: Point
    waist_right: Point
    hem_left: Point
    hem_right: Point


class Garment(BaseModel):
    id: str
    category: Category
    texture_path: str
    anchors: GarmentAnchors
    anchors_verified: bool = False
