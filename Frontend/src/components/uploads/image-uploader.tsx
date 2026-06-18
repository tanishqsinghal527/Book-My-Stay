"use client";

import Image from "next/image";
import { useRef, useState } from "react";
import { ImagePlus, Loader2, Trash2, Upload } from "lucide-react";
import { imagesApi } from "@/lib/api/images";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import type { UploadImageResDTO } from "@/types/backend";

type UploadItem = UploadImageResDTO & { progress?: number };
type PendingImage = { file: File; previewUrl: string; id: string };

export function ImageUploader({
  value,
  onChange,
  min = 1,
  label,
}: {
  value: UploadImageResDTO[];
  onChange: (images: UploadImageResDTO[]) => void;
  min?: number;
  label: string;
}) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [uploading, setUploading] = useState<UploadItem[]>([]);
  const [pending, setPending] = useState<PendingImage[]>([]);
  const [error, setError] = useState("");

  function addFiles(files: FileList | File[]) {
    const list = Array.from(files);
    setError("");
    setPending((items) => [
      ...items,
      ...list.map((file) => ({
        file,
        previewUrl: URL.createObjectURL(file),
        id: `${file.name}-${file.size}-${crypto.randomUUID()}`,
      })),
    ]);
  }

  async function uploadFiles() {
    if (pending.length < min) {
      setError(`Add at least ${min} image${min === 1 ? "" : "s"} before uploading.`);
      return;
    }
    const placeholders = pending.map((image) => ({ imageUrl: image.previewUrl, publicId: image.id, progress: 1 }));
    setUploading(placeholders);
    const uploaded: UploadImageResDTO[] = [];
    for (const image of pending) {
      const result = await imagesApi.upload(image.file, (progress) => {
        setUploading((items) => items.map((item) => (item.publicId === image.id ? { ...item, progress } : item)));
      });
      uploaded.push(result);
    }
    setUploading([]);
    setPending([]);
    onChange([...value, ...uploaded]);
  }

  return (
    <div className="space-y-3">
      <div
        role="button"
        tabIndex={0}
        onClick={() => inputRef.current?.click()}
        onKeyDown={(event) => event.key === "Enter" && inputRef.current?.click()}
        onDrop={(event) => {
          event.preventDefault();
          addFiles(event.dataTransfer.files);
        }}
        onDragOver={(event) => event.preventDefault()}
        className="flex min-h-36 cursor-pointer flex-col items-center justify-center rounded-lg border border-dashed bg-muted/50 p-6 text-center focus-ring"
      >
        <ImagePlus className="mb-2 h-8 w-8 text-primary" />
        <p className="font-medium">{label}</p>
        <p className="text-sm text-muted-foreground">Add images here first. Minimum {min}. Upload starts only after you click the upload button.</p>
        <input ref={inputRef} className="hidden" type="file" accept="image/*" multiple onChange={(event) => event.target.files && addFiles(event.target.files)} />
      </div>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-muted-foreground">{pending.length} ready to upload · {value.length} uploaded</p>
        <Button type="button" variant="outline" onClick={() => void uploadFiles()} disabled={uploading.length > 0 || pending.length < min}>
          <Upload className="h-4 w-4" />
          Upload images
        </Button>
      </div>
      {error ? <p className="text-sm text-destructive">{error}</p> : null}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        {pending.map((image) => (
          <Card key={image.id} className="overflow-hidden">
            <div className="relative aspect-video bg-muted">
              <Image src={image.previewUrl} alt={image.file.name} fill className="object-cover" />
            </div>
            <div className="flex items-center justify-between p-2 text-xs">
              <span className="truncate">{image.file.name}</span>
              <Button variant="ghost" size="icon" onClick={() => setPending((items) => items.filter((item) => item.id !== image.id))} aria-label="Remove pending image">
                <Trash2 className="h-4 w-4" />
              </Button>
            </div>
          </Card>
        ))}
        {value.map((image) => (
          <Card key={image.publicId} className="overflow-hidden">
            <div className="relative aspect-video bg-muted">
              <Image src={image.imageUrl} alt="Uploaded hotel" fill className="object-cover" />
            </div>
            <div className="flex items-center justify-between p-2 text-xs">
              <span className="truncate">{image.publicId}</span>
              <Button variant="ghost" size="icon" onClick={() => onChange(value.filter((item) => item.publicId !== image.publicId))} aria-label="Remove image">
                <Trash2 className="h-4 w-4" />
              </Button>
            </div>
          </Card>
        ))}
        {uploading.map((image) => (
          <Card key={image.publicId} className="overflow-hidden">
            <div className="relative aspect-video bg-muted">
              <Image src={image.imageUrl} alt="Uploading preview" fill className="object-cover opacity-70" />
              <div className="absolute inset-0 flex items-center justify-center bg-black/30 text-white">
                <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                {image.progress}%
              </div>
            </div>
          </Card>
        ))}
      </div>
    </div>
  );
}
