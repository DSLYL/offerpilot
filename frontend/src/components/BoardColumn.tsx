import { Badge, Button, Space, Tag, Typography } from 'antd'
import type { JobApplication } from '../types/domain'
import { useDraggable, useDroppable } from '@dnd-kit/core'
import dayjs from 'dayjs'
import { priorityColor } from '../constants/application'
import type { ColumnDef } from '../constants/application'

const { Text, Paragraph } = Typography

export function BoardColumn({
  column,
  items,
  onOpen,
}: {
  column: ColumnDef
  items: JobApplication[]
  onOpen: (id: number) => void
}) {
  const { setNodeRef, isOver } = useDroppable({ id: column.key })
  return (
    <section ref={setNodeRef} className={`column ${isOver ? 'column-over' : ''}`}>
      <div className="column-head">
        <Badge color={column.tone === 'default' ? '#8c8c8c' : undefined} status={column.tone as never} />
        <Text strong>{column.label}</Text>
        <Tag>{items.length}</Tag>
      </div>
      <div className="column-list">
        {items.map((item) => (
          <ApplicationCard key={item.id} item={item} onOpen={onOpen} />
        ))}
      </div>
    </section>
  )
}

function deadlineUrgency(deadline?: string): { label: string; color: string } | null {
  if (!deadline) return null
  const days = dayjs(deadline).diff(dayjs(), 'day')
  if (days < 0) return { label: `已截止`, color: 'default' }
  if (days <= 3) return { label: `${days}天后截止`, color: 'red' }
  if (days <= 7) return { label: `${days}天后截止`, color: 'orange' }
  return { label: `${days}天`, color: 'default' }
}

export function ApplicationCard({ item, onOpen }: { item: JobApplication; onOpen: (id: number) => void }) {
  const { attributes, listeners, setNodeRef, transform, isDragging } = useDraggable({ id: item.id })
  const style = transform
    ? { transform: `translate3d(${transform.x}px, ${transform.y}px, 0)` }
    : undefined
  const urgency = deadlineUrgency(item.deadline)

  return (
    <article
      ref={setNodeRef}
      style={style}
      className={`job-card ${isDragging ? 'dragging' : ''}`}
      data-priority={item.priority}
      onDoubleClick={() => onOpen(item.id)}
      {...listeners}
      {...attributes}
    >
      <div className="job-card-title">
        <Text strong>{item.company}</Text>
        <Space size={4}>
          {urgency && (
            <Tag color={urgency.color} style={{ fontSize: 11 }}>
              {urgency.label}
            </Tag>
          )}
          <Tag color={priorityColor[item.priority]} style={{ fontSize: 11 }}>
            {item.priority === 'HIGH' ? '高' : item.priority === 'MEDIUM' ? '中' : '低'}
          </Tag>
        </Space>
      </div>
      <Paragraph ellipsis={{ rows: 2 }} style={{ marginBottom: 4 }}>{item.title}</Paragraph>
      <Space size={[4, 4]} wrap style={{ marginBottom: 4 }}>
        {item.city && <Tag style={{ fontSize: 11 }}>{item.city}</Tag>}
        {item.jobType && <Tag style={{ fontSize: 11 }}>{item.jobType}</Tag>}
      </Space>
      <Space size={4}>
        {item.sourceUrl && (
          <Button
            size="small"
            type="link"
            href={item.sourceUrl}
            target="_blank"
            onClick={(event) => event.stopPropagation()}
          >
            投递官网
          </Button>
        )}
        <Button size="small" type="link" onClick={() => onOpen(item.id)}>
          查看详情
        </Button>
      </Space>
    </article>
  )
}
